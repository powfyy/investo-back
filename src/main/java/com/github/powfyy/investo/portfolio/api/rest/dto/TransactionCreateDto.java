package com.github.powfyy.investo.portfolio.api.rest.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Новая операция на одном счёте. Для сделок, переводов бумаг, погашения и начальной позиции
 * укажите инструмент, количество и цену. Для денежных операций укажите сумму.
 * Отдельную комиссию или налог передавайте в {@code amount} без повторного списания в одноимённом поле.
 *
 * @param accountId идентификатор счёта
 * @param type тип операции
 * @param currency код валюты операции
 * @param instrumentId идентификатор инструмента в локальном справочнике
 * @param quantity количество бумаг в штуках
 * @param price цена одной бумаги в валюте операции
 * @param amount сумма денежной операции, для операций с бумагами поле нужно пропустить
 * @param commission сумма в валюте операции. При пропуске или {@code null} для BUY и SELL действует тариф счёта,
 *                   для остальных операций или при отсутствии тарифа комиссия равна нулю
 * @param tax налог в валюте операции, по умолчанию ноль
 * @param transactionDate момент операции, определяющий её место в журнале
 * @param description комментарий к операции
 */
public record TransactionCreateDto(
    @NotNull UUID accountId,
    @NotBlank String type,
    @NotBlank @Size(min = 3, max = 3) String currency,
    @Positive Long instrumentId,
    @Positive @Digits(integer = 16, fraction = 8) BigDecimal quantity,
    @Positive @Digits(integer = 14, fraction = 10) BigDecimal price,
    @Positive @Digits(integer = 16, fraction = 8) BigDecimal amount,
    @PositiveOrZero @Digits(integer = 16, fraction = 8) BigDecimal commission,
    @PositiveOrZero @Digits(integer = 16, fraction = 8) BigDecimal tax,
    @NotNull @PastOrPresent Instant transactionDate,
    String description
) {
}
