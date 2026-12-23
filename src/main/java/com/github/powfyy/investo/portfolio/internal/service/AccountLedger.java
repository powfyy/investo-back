package com.github.powfyy.investo.portfolio.internal.service;

import com.github.powfyy.investo.portfolio.internal.entity.portfolio.*;
import com.github.powfyy.investo.portfolio.internal.repository.portfolio.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.HashSet;

import static java.math.BigDecimal.ZERO;

/**
 * Восстанавливает остатки одного счёта из журнала. Деньги учитываются по валютам, бумаги по инструментам.
 * Средства других счетов не участвуют в проверке доступного остатка.
 */
@Component
@RequiredArgsConstructor
public class AccountLedger {

    private final PortfolioTransactionRepository transactions;
    private final PortfolioCashBalanceRepository cash;
    private final PortfolioAssetRepository assets;
    private final ApplicationEventPublisher events;

    /**
     * Применяет операции по времени, при совпадении времени использует порядок записи.
     * После каждой операции проверяет остатки с учётом комиссии и налога. Удаляет строки с нулевым остатком.
     * Вызывающий сервис удерживает блокировку портфеля до завершения транзакции.
     *
     * @param account счёт, журнал которого изменился
     * @throws ResponseStatusException если на любом шаге не хватает денег или бумаг либо превышена разрядность
     */
    public void rebuild(PortfolioAccountEntity account) {
        var id = account.getId();
        var history = transactions.findAllByAccountIdOrderByTransactionDateAscEntryOrderAsc(id);
        var balances = new HashMap<String, PortfolioCashBalanceEntity>();
        var positions = new HashMap<Long, PortfolioAssetEntity>();
        for (var row : cash.findAllByAccountId(id)) {
            row.setBalance(ZERO);
            balances.put(row.getCurrency(), row);
        }
        for (var row : assets.findAllByAccountId(id)) {
            reset(row);
            positions.put(row.getInstrument().getId(), row);
        }

        for (var t : history) {
            var balance = balances.computeIfAbsent(t.getCurrency(), currency -> {
                var row = new PortfolioCashBalanceEntity();
                row.setAccount(account);
                row.setCurrency(currency);
                return row;
            });
            var amount = t.getAmount();
            var delta = switch (t.getType()) {
                case BUY, WITHDRAWAL, COMMISSION, TAX -> amount.negate();
                case TRANSFER_IN, TRANSFER_OUT -> ZERO;
                case OPENING_BALANCE -> t.getInstrument() == null ? amount : ZERO;
                case SELL, DEPOSIT, DIVIDEND, COUPON, INTEREST, REDEMPTION, AMORTIZATION -> amount;
            };
            delta = delta.subtract(t.getCommission()).subtract(t.getTax());
            var next = balance.getBalance().add(delta);
            if (next.signum() < 0) {
                throw shortage("INSUFFICIENT_FUNDS", "Недостаточно денег на счёте", t,
                    balance.getBalance(), delta.negate());
            }
            balance.setBalance(checked(next));

            if (t.getInstrument() != null && t.getQuantity() != null) {
                var position = positions.computeIfAbsent(t.getInstrument().getId(), key -> {
                    var row = new PortfolioAssetEntity();
                    row.setAccount(account);
                    row.setInstrument(t.getInstrument());
                    reset(row);
                    return row;
                });
                apply(position, t);
            }
        }
        for (var row : balances.values()) {
            if (row.getBalance().signum() > 0) {
                cash.save(row);
            } else if (row.getId() != null) {
                cash.delete(row);
            }
        }
        var added = new HashSet<Long>();
        for (var row : positions.values()) {
            if (row.getQuantity().signum() > 0) {
                if (row.getId() == null) {
                    added.add(row.getInstrument().getId());
                }
                assets.save(row);
            } else if (row.getId() != null) {
                assets.delete(row);
            }
        }
        if (!added.isEmpty()) {
            events.publishEvent(new InstrumentsAdded(added));
        }
    }

    private void reset(PortfolioAssetEntity row) {
        row.setQuantity(ZERO);
        row.setAveragePurchasePrice(ZERO);
        row.setCostBasis(ZERO);
    }

    /**
     * При поступлении бумаг добавляет к себестоимости сумму и комиссию операции.
     * При выбытии уменьшает себестоимость пропорционально оставшемуся количеству, сохраняя среднюю цену.
     */
    private void apply(PortfolioAssetEntity row, PortfolioTransactionEntity t) {
        var quantity = row.getQuantity();
        switch (t.getType()) {
            case BUY, TRANSFER_IN, OPENING_BALANCE -> {
                var total = checked(quantity.add(t.getQuantity()));
                var cost = checked(row.getCostBasis().add(t.getAmount()).add(t.getCommission()));
                row.setQuantity(total);
                row.setCostBasis(cost);
                var average = cost.divide(total, 10, RoundingMode.HALF_UP);
                if (average.precision() > 24) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Слишком высокая средняя цена");
                }
                row.setAveragePurchasePrice(average);
            }
            case SELL, TRANSFER_OUT, REDEMPTION -> {
                var remaining = quantity.subtract(t.getQuantity());
                if (remaining.signum() < 0) {
                    throw shortage("INSUFFICIENT_POSITION", "Недостаточно бумаг на счёте", t, quantity, t.getQuantity());
                }
                row.setQuantity(remaining);
                row.setCostBasis(row.getCostBasis().multiply(remaining).divide(quantity, 8, RoundingMode.HALF_UP));
            }
            default -> throw new ResponseStatusException(HttpStatus.CONFLICT, "Неизвестное движение бумаг");
        }
    }

    /**
     * Проверяет, что целая часть значения помещается в 16 разрядов столбца {@code numeric(24, 8)}.
     */
    public static BigDecimal checked(BigDecimal value) {
        if (value.precision() - value.scale() > 16) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Превышена разрядность суммы или количества");
        }
        return value;
    }

    /**
     * Формирует ошибку 422 с доступным и требуемым количеством денег или бумаг на момент нарушения.
     */
    private ResponseStatusException shortage(String code, String message, PortfolioTransactionEntity t,
                                             BigDecimal available, BigDecimal required) {
        var error = new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, message);
        var body = error.getBody();
        body.setProperty("code", code);
        body.setProperty("accountId", t.getAccount().getId());
        body.setProperty("transactionDate", t.getTransactionDate());
        body.setProperty("currency", t.getCurrency());
        if (t.getInstrument() != null) {
            body.setProperty("instrumentId", t.getInstrument().getId());
        }
        body.setProperty("available", available);
        body.setProperty("required", required);
        return error;
    }
}
