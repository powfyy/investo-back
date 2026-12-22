package com.github.powfyy.investo.portfolio.internal.service;

import com.github.powfyy.investo.portfolio.api.rest.dto.*;
import com.github.powfyy.investo.portfolio.internal.entity.enumeration.TransactionType;
import com.github.powfyy.investo.portfolio.internal.entity.portfolio.*;
import com.github.powfyy.investo.portfolio.internal.repository.instrument.InstrumentRepository;
import com.github.powfyy.investo.portfolio.internal.repository.portfolio.PortfolioTransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static java.math.BigDecimal.ZERO;

/**
 * Ведёт журнал операций. Каждое изменение и пересчёт остатков счёта выполняются в одной транзакции.
 * Если история приводит к нехватке средств или бумаг, изменение откатывается.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TransactionService {

    private final PortfolioService portfolios;
    private final PortfolioTransactionRepository transactions;
    private final InstrumentRepository instruments;
    private final AccountLedger ledger;

    /**
     * Выбирает операции по времени и порядку ввода. При {@code accountId == null} включает все счета портфеля.
     */
    public List<TransactionDto> list(UUID owner, UUID id, UUID accountId) {
        portfolios.owned(owner, id);
        if (accountId == null) {
            return transactions.findAllByAccountPortfolioIdOrderByTransactionDateAscEntryOrderAsc(id)
                .stream().map(this::dto).toList();
        }
        portfolios.account(id, accountId);
        return transactions.findAllByAccountIdOrderByTransactionDateAscEntryOrderAsc(accountId)
            .stream().map(this::dto).toList();
    }

    /**
     * Возвращает операцию, только если её счёт входит в портфель текущего владельца.
     */
    public TransactionDto get(UUID owner, UUID id, UUID transactionId) {
        portfolios.owned(owner, id);
        return dto(find(id, transactionId));
    }

    /**
     * Записывает операцию на активном счёте и проверяет историю, включая операции после указанной даты.
     */
    @Transactional
    public TransactionDto create(UUID owner, UUID id, TransactionCreateDto request) {
        portfolios.lock(owner, id);
        var account = portfolios.account(id, request.accountId());
        requireActive(account);
        var t = new PortfolioTransactionEntity();
        t.setAccount(account);
        try {
            t.setType(TransactionType.valueOf(request.type()));
        } catch (IllegalArgumentException ex) {
            throw invalid("Неизвестный тип операции");
        }
        t.setCurrency(PortfolioService.currency(request.currency()));
        setInstrument(t, request.instrumentId());
        t.setQuantity(request.quantity());
        t.setPrice(request.price());
        setCommission(t, request.commission());
        t.setTax(Objects.requireNonNullElse(request.tax(), ZERO));
        t.setTransactionDate(request.transactionDate());
        t.setDescription(request.description());
        calculateAmount(t, request.amount());
        transactions.save(t);
        ledger.rebuild(account);
        return dto(t);
    }

    /**
     * Исправляет параметры операции в рамках прежнего счёта и типа. Затем пересчитывает весь журнал счёта.
     */
    @Transactional
    public TransactionDto patch(UUID owner, UUID id, UUID transactionId, TransactionPatchDto request) {
        portfolios.lock(owner, id);
        var t = find(id, transactionId);
        requireActive(t.getAccount());
        request.getCurrency().ifPresent(value -> t.setCurrency(PortfolioService.currency(value)));
        request.getInstrumentId().ifPresent(value -> setInstrument(t, value));
        request.getPrice().ifPresent(t::setPrice);
        request.getQuantity().ifPresent(t::setQuantity);
        request.getCommission().ifPresent(value -> setCommission(t, value));
        request.getTax().ifPresent(value -> t.setTax(Objects.requireNonNullElse(value, ZERO)));
        request.getTransactionDate().ifPresent(t::setTransactionDate);
        request.getDescription().ifPresent(t::setDescription);
        calculateAmount(t, request.getAmount().orElse(t.getPrice() == null ? t.getAmount() : null));
        ledger.rebuild(t.getAccount());
        return dto(t);
    }

    /**
     * Удаляет запись и проверяет, можно ли выполнить остальные операции без неё.
     */
    @Transactional
    public void delete(UUID owner, UUID id, UUID transactionId) {
        portfolios.lock(owner, id);
        var t = find(id, transactionId);
        var account = t.getAccount();
        requireActive(account);
        transactions.delete(t);
        ledger.rebuild(account);
    }

    private PortfolioTransactionEntity find(UUID id, UUID transactionId) {
        return transactions.findByIdAndAccountPortfolioId(transactionId, id).orElseThrow(PortfolioService::missing);
    }

    private void requireActive(PortfolioAccountEntity account) {
        if (account.isArchived() || account.getPortfolio().isArchived()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Портфель или счёт в архиве");
        }
    }

    private void setInstrument(PortfolioTransactionEntity t, Long id) {
        t.setInstrument(id == null ? null : instruments.findById(id).orElseThrow(PortfolioService::missing));
    }

    /**
     * Явная сумма, включая ноль, отключает расчёт по тарифу. При пропуске поля в PATCH
     * метод не вызывается, поэтому сохраняется ставка или сумма исходной операции.
     */
    private void setCommission(PortfolioTransactionEntity t, BigDecimal commission) {
        boolean trade = t.getType() == TransactionType.BUY || t.getType() == TransactionType.SELL;
        t.setAppliedCommissionRate(trade && commission == null ? t.getAccount().getCommissionRate() : null);
        t.setCommission(Objects.requireNonNullElse(commission, ZERO));
    }

    /**
     * Проверяет набор полей для типа операции и определяет сумму до комиссий и налогов.
     * Для движения бумаг умножает количество на цену в валюте инструмента и округляет до восьми знаков.
     * Для денежных операций использует переданную сумму.
     * Комиссию по сохранённой ставке округляет до точности денежных сумм в журнале.
     *
     * @param t операция, в которую записывается рассчитанная сумма
     * @param amount сумма денежной операции или {@code null}, если сумму определяет сервер
     */
    private void calculateAmount(PortfolioTransactionEntity t, BigDecimal amount) {
        if (t.getType() == TransactionType.COMMISSION && t.getCommission().signum() != 0
            || t.getType() == TransactionType.TAX && t.getTax().signum() != 0) {
            throw invalid("Для отдельной комиссии или налога укажите сумму только в amount");
        }
        var instrument = t.getInstrument();
        boolean securities = switch (t.getType()) {
            case BUY, SELL, TRANSFER_IN, TRANSFER_OUT, REDEMPTION -> true;
            case OPENING_BALANCE -> instrument != null;
            default -> false;
        };
        if (securities) {
            if (instrument == null || t.getQuantity() == null || t.getPrice() == null || amount != null) {
                throw invalid("Укажите инструмент, количество и цену за единицу. Сумма рассчитывается сервером");
            }
            if (!instrument.getCurrency().equals(t.getCurrency())) {
                throw invalid("Валюта сделки должна совпадать с валютой инструмента");
            }
            amount = t.getQuantity().multiply(t.getPrice()).setScale(8, RoundingMode.HALF_UP);
        } else {
            if (t.getQuantity() != null || t.getPrice() != null) {
                throw invalid("Для денежной операции укажите сумму без количества и цены");
            }
            switch (t.getType()) {
                case DIVIDEND, COUPON, AMORTIZATION -> {
                    if (instrument == null) {
                        throw invalid("Укажите инструмент");
                    }
                }
                case DEPOSIT, WITHDRAWAL, INTEREST -> {
                    if (instrument != null) {
                        throw invalid("Для операции не нужен инструмент");
                    }
                }
                default -> { }
            }
        }
        if (amount == null || amount.signum() <= 0) {
            throw invalid("Сумма должна быть положительной");
        }
        t.setAmount(AccountLedger.checked(amount));
        if (t.getAppliedCommissionRate() != null) {
            var commission = amount.multiply(t.getAppliedCommissionRate()).movePointLeft(2);
            t.setCommission(commission.setScale(8, RoundingMode.HALF_UP));
        }
    }

    private ResponseStatusException invalid(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private TransactionDto dto(PortfolioTransactionEntity t) {
        return new TransactionDto(t.getId(), t.getAccount().getId(), t.getType().name(), t.getCurrency(),
            t.getInstrument() == null ? null : t.getInstrument().getId(), t.getQuantity(), t.getPrice(),
            t.getAmount(), t.getCommission(), t.getAppliedCommissionRate(), t.getTax(),
            t.getTransactionDate(), t.getDescription());
    }
}
