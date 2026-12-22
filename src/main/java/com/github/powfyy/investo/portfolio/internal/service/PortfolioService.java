package com.github.powfyy.investo.portfolio.internal.service;

import com.github.powfyy.investo.portfolio.api.rest.dto.*;
import com.github.powfyy.investo.portfolio.internal.entity.portfolio.*;
import com.github.powfyy.investo.portfolio.internal.repository.portfolio.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Currency;
import java.util.List;
import java.util.UUID;

/**
 * Управляет портфелями и счетами. Перед изменениями блокирует строку портфеля до конца транзакции.
 * Эту же блокировку использует журнал операций при пересчёте остатков.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PortfolioService {

    private final PortfolioRepository portfolios;
    private final PortfolioAccountRepository accounts;
    private final PortfolioTransactionRepository transactions;
    private final PortfolioAssetRepository assets;
    private final PortfolioCashBalanceRepository cash;

    /**
     * Выбирает все портфели владельца, включая архивные, с сортировкой по названию.
     */
    public List<PortfolioDto> list(UUID owner) {
        return portfolios.findAllByOwnerIdOrderByName(owner).stream().map(this::dto).toList();
    }

    /**
     * Проверяет владельца и возвращает параметры портфеля без расчёта рыночной стоимости.
     */
    public PortfolioDto get(UUID owner, UUID id) {
        return dto(owned(owner, id));
    }

    /**
     * Сохраняет портфель и счёт «Основной» в одной транзакции.
     */
    @Transactional
    public PortfolioDto create(UUID owner, PortfolioCreateDto request) {
        var portfolio = new PortfolioEntity();
        portfolio.setOwnerId(owner);
        portfolio.setName(request.name().strip());
        portfolio.setDescription(request.description());
        if (request.mainCurrency() != null) {
            portfolio.setMainCurrency(currency(request.mainCurrency()));
        }
        portfolio.setTargetAmount(request.targetAmount());
        portfolio.setTargetDate(request.targetDate());
        portfolio.setColor(request.color());
        portfolios.save(portfolio);
        addAccount(portfolio, new AccountCreateDto("Основной", null, null));
        return dto(portfolio);
    }

    /**
     * Обновляет только переданные поля. Смена валюты оценки сохраняет исходные суммы операций.
     */
    @Transactional
    public PortfolioDto patch(UUID owner, UUID id, PortfolioPatchDto request) {
        var portfolio = lock(owner, id);
        request.getName().ifPresent(value -> portfolio.setName(value.strip()));
        request.getDescription().ifPresent(portfolio::setDescription);
        request.getMainCurrency().ifPresent(value -> portfolio.setMainCurrency(currency(value)));
        request.getTargetAmount().ifPresent(portfolio::setTargetAmount);
        request.getTargetDate().ifPresent(portfolio::setTargetDate);
        request.getColor().ifPresent(portfolio::setColor);
        request.getArchived().ifPresent(portfolio::setArchived);
        return dto(portfolio);
    }

    /**
     * Удаляет портфель. Связанные счета, снимки и данные счетов удаляются каскадно в базе данных.
     */
    @Transactional
    public void delete(UUID owner, UUID id) {
        portfolios.delete(lock(owner, id));
    }

    /**
     * После проверки владельца возвращает счета от самого раннего к последнему созданному.
     */
    public List<AccountDto> accounts(UUID owner, UUID id) {
        owned(owner, id);
        return accounts.findAllByPortfolioIdOrderByCreatedDate(id).stream().map(this::dto).toList();
    }

    /**
     * Проверяет владельца портфеля и принадлежность счёта этому портфелю.
     */
    public AccountDto getAccount(UUID owner, UUID id, UUID accountId) {
        owned(owner, id);
        return dto(account(id, accountId));
    }

    /**
     * Добавляет счёт в портфель владельца. Начальные остатки задаются через журнал операций.
     */
    @Transactional
    public AccountDto createAccount(UUID owner, UUID id, AccountCreateDto request) {
        return dto(addAccount(lock(owner, id), request));
    }

    private PortfolioAccountEntity addAccount(PortfolioEntity portfolio, AccountCreateDto request) {
        var account = new PortfolioAccountEntity();
        account.setPortfolio(portfolio);
        account.setName(request.name().strip());
        account.setBroker(request.broker());
        account.setCommissionRate(request.commissionRate());
        return accounts.save(account);
    }

    /**
     * Обновляет параметры счёта без пересчёта истории. Архивный счёт остаётся доступен для чтения.
     */
    @Transactional
    public AccountDto patchAccount(UUID owner, UUID id, UUID accountId, AccountPatchDto request) {
        lock(owner, id);
        var account = account(id, accountId);
        request.getName().ifPresent(value -> account.setName(value.strip()));
        request.getBroker().ifPresent(account::setBroker);
        request.getCommissionRate().ifPresent(account::setCommissionRate);
        request.getArchived().ifPresent(account::setArchived);
        return dto(account);
    }

    /**
     * Отклоняет удаление счёта с остатками, позициями или историей, даже если его баланс равен нулю.
     */
    @Transactional
    public void deleteAccount(UUID owner, UUID id, UUID accountId) {
        lock(owner, id);
        var account = account(id, accountId);
        if (transactions.existsByAccountId(accountId) || cash.existsByAccountId(accountId)
            || assets.existsByAccountId(accountId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Счёт с историей можно только архивировать");
        }
        accounts.delete(account);
    }

    /**
     * Возвращает портфель владельца или выдаёт ошибку 404, не раскрывая существование чужого портфеля.
     */
    PortfolioEntity owned(UUID owner, UUID id) {
        return portfolios.findByIdAndOwnerId(id, owner).orElseThrow(PortfolioService::missing);
    }

    /**
     * Проверяет владельца и получает эксклюзивную блокировку для изменения портфеля или его счетов.
     * Вызывать внутри транзакции до чтения изменяемых данных счёта.
     */
    PortfolioEntity lock(UUID owner, UUID id) {
        return portfolios.findLockedByIdAndOwnerId(id, owner).orElseThrow(PortfolioService::missing);
    }

    /**
     * Проверяет принадлежность счёта портфелю. Вызывающий код должен предварительно проверить владельца.
     */
    PortfolioAccountEntity account(UUID id, UUID accountId) {
        return accounts.findByIdAndPortfolioId(accountId, id).orElseThrow(PortfolioService::missing);
    }

    static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    /**
     * Проверяет код валюты через {@link Currency#getInstance(String)}. Наличие рыночного курса проверяется при оценке.
     */
    static String currency(String code) {
        try {
            return Currency.getInstance(code).getCurrencyCode();
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Некорректная валюта");
        }
    }

    private PortfolioDto dto(PortfolioEntity p) {
        return new PortfolioDto(p.getId(), p.getName(), p.getDescription(), p.getMainCurrency(),
            p.getTargetAmount(), p.getTargetDate(), p.getColor(), p.isArchived());
    }

    private AccountDto dto(PortfolioAccountEntity a) {
        return new AccountDto(a.getId(), a.getName(), a.getBroker(), a.getCommissionRate(), a.isArchived());
    }
}
