package com.github.powfyy.investo.portfolio.api.rest;

import com.github.powfyy.investo.portfolio.api.rest.dto.*;
import com.github.powfyy.investo.portfolio.internal.service.PortfolioService;
import com.github.powfyy.investo.portfolio.internal.service.PortfolioViewService;
import com.github.powfyy.investo.portfolio.internal.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Управление портфелями текущего пользователя. Идентификатор владельца берётся из {@code sub} токена JWT.
 * Для чужого и отсутствующего портфеля API возвращает одинаковый статус 404.
 */
@RestController
@RequestMapping("/portfolios")
@RequiredArgsConstructor
public class PortfolioController {

    private final PortfolioService portfolios;
    private final TransactionService transactions;
    private final PortfolioViewService views;

    /**
     * Возвращает портфели владельца в алфавитном порядке, включая архивные.
     */
    @GetMapping
    public List<PortfolioDto> portfolios(@AuthenticationPrincipal Jwt jwt) {
        return portfolios.list(UUID.fromString(jwt.getSubject()));
    }

    /**
     * Возвращает настройки портфеля и его финансовую цель.
     */
    @GetMapping("/{id}")
    public PortfolioDto getPortfolio(@AuthenticationPrincipal Jwt jwt,
                                     @PathVariable UUID id) {
        return portfolios.get(UUID.fromString(jwt.getSubject()), id);
    }

    /**
     * Создаёт портфель с основным счётом. По умолчанию для оценки используется рубль.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PortfolioDto createPortfolio(@AuthenticationPrincipal Jwt jwt,
                                        @Valid @RequestBody PortfolioCreateDto request) {
        return portfolios.create(UUID.fromString(jwt.getSubject()), request);
    }

    /**
     * Обновляет переданные настройки портфеля, включая валюту оценки и признак архивации.
     */
    @PatchMapping("/{id}")
    public PortfolioDto patchPortfolio(@AuthenticationPrincipal Jwt jwt,
                                       @PathVariable UUID id,
                                       @Valid @RequestBody PortfolioPatchDto request) {
        return portfolios.patch(UUID.fromString(jwt.getSubject()), id, request);
    }

    /**
     * Удаляет портфель вместе со счетами, операциями, остатками и историческими снимками.
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePortfolio(@AuthenticationPrincipal Jwt jwt,
                                @PathVariable UUID id) {
        portfolios.delete(UUID.fromString(jwt.getSubject()), id);
    }

    /**
     * Возвращает счета портфеля в порядке создания, включая архивные.
     */
    @GetMapping("/{id}/accounts")
    public List<AccountDto> accounts(@AuthenticationPrincipal Jwt jwt,
                                     @PathVariable UUID id) {
        return portfolios.accounts(UUID.fromString(jwt.getSubject()), id);
    }

    /**
     * Возвращает настройки счёта, если он принадлежит указанному портфелю.
     */
    @GetMapping("/{id}/accounts/{accountId}")
    public AccountDto getAccount(@AuthenticationPrincipal Jwt jwt,
                                 @PathVariable UUID id,
                                 @PathVariable UUID accountId) {
        return portfolios.getAccount(UUID.fromString(jwt.getSubject()), id, accountId);
    }

    /**
     * Открывает в портфеле отдельный счёт без позиций и денег.
     */
    @PostMapping("/{id}/accounts")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountDto createAccount(@AuthenticationPrincipal Jwt jwt,
                                    @PathVariable UUID id,
                                    @Valid @RequestBody AccountCreateDto request) {
        return portfolios.createAccount(UUID.fromString(jwt.getSubject()), id, request);
    }

    /**
     * Обновляет настройки счёта. Изменение тарифа сохраняет фактические комиссии прошлых операций.
     */
    @PatchMapping("/{id}/accounts/{accountId}")
    public AccountDto patchAccount(@AuthenticationPrincipal Jwt jwt,
                                   @PathVariable UUID id,
                                   @PathVariable UUID accountId,
                                   @Valid @RequestBody AccountPatchDto request) {
        return portfolios.patchAccount(UUID.fromString(jwt.getSubject()), id, accountId, request);
    }

    /**
     * Удаляет пустой счёт. При наличии операций или остатков возвращает статус 409.
     */
    @DeleteMapping("/{id}/accounts/{accountId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAccount(@AuthenticationPrincipal Jwt jwt,
                              @PathVariable UUID id,
                              @PathVariable UUID accountId) {
        portfolios.deleteAccount(UUID.fromString(jwt.getSubject()), id, accountId);
    }

    /**
     * Возвращает журнал в хронологическом порядке. Параметр {@code accountId} ограничивает выборку одним счётом.
     */
    @GetMapping("/{id}/transactions")
    public List<TransactionDto> transactions(@AuthenticationPrincipal Jwt jwt,
                                             @PathVariable UUID id,
                                             @RequestParam(required = false) UUID accountId) {
        return transactions.list(UUID.fromString(jwt.getSubject()), id, accountId);
    }

    /**
     * Возвращает операцию по её идентификатору в пределах портфеля.
     */
    @GetMapping("/{id}/transactions/{transactionId}")
    public TransactionDto getTransaction(@AuthenticationPrincipal Jwt jwt,
                                         @PathVariable UUID id,
                                         @PathVariable UUID transactionId) {
        return transactions.get(UUID.fromString(jwt.getSubject()), id, transactionId);
    }

    /**
     * Регистрирует операцию. Если на счёте не хватает денег или бумаг, возвращает статус 422.
     */
    @PostMapping("/{id}/transactions")
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionDto createTransaction(@AuthenticationPrincipal Jwt jwt,
                                            @PathVariable UUID id,
                                            @Valid @RequestBody TransactionCreateDto request) {
        return transactions.create(UUID.fromString(jwt.getSubject()), id, request);
    }

    /**
     * Исправляет операцию и проверяет остатки после всех последующих операций счёта.
     */
    @PatchMapping("/{id}/transactions/{transactionId}")
    public TransactionDto patchTransaction(@AuthenticationPrincipal Jwt jwt,
                                           @PathVariable UUID id,
                                           @PathVariable UUID transactionId,
                                           @Valid @RequestBody TransactionPatchDto request) {
        return transactions.patch(UUID.fromString(jwt.getSubject()), id, transactionId, request);
    }

    /**
     * Удаляет операцию, только если оставшаяся история не приводит к отрицательным остаткам.
     */
    @DeleteMapping("/{id}/transactions/{transactionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTransaction(@AuthenticationPrincipal Jwt jwt,
                                  @PathVariable UUID id,
                                  @PathVariable UUID transactionId) {
        transactions.delete(UUID.fromString(jwt.getSubject()), id, transactionId);
    }

    /**
     * Возвращает позиции по счетам. Для одного счёта укажите {@code accountId}.
     */
    @GetMapping("/{id}/positions")
    public List<PositionDto> positions(@AuthenticationPrincipal Jwt jwt,
                                       @PathVariable UUID id,
                                       @RequestParam(required = false) UUID accountId) {
        return views.positions(UUID.fromString(jwt.getSubject()), id, accountId);
    }

    /**
     * Возвращает остатки отдельно по счетам и валютам. Для одного счёта укажите {@code accountId}.
     */
    @GetMapping("/{id}/cash")
    public List<CashDto> cash(@AuthenticationPrincipal Jwt jwt,
                              @PathVariable UUID id,
                              @RequestParam(required = false) UUID accountId) {
        return views.cash(UUID.fromString(jwt.getSubject()), id, accountId);
    }

    /**
     * Оценивает весь портфель или выбранный через {@code accountId} счёт в валюте портфеля.
     */
    @GetMapping("/{id}/summary")
    public SummaryDto summary(@AuthenticationPrincipal Jwt jwt,
                              @PathVariable UUID id,
                              @RequestParam(required = false) UUID accountId) {
        return views.summary(UUID.fromString(jwt.getSubject()), id, accountId);
    }
}
