package com.github.powfyy.investo.portfolio.api.rest.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Запись журнала счёта. Направление движения денег и бумаг задаёт тип операции.
 * При совпадении времени операции упорядочены по очерёдности записи.
 *
 * @param id идентификатор операции
 * @param accountId идентификатор счёта
 * @param type тип операции
 * @param currency код валюты операции
 * @param instrumentId идентификатор инструмента в локальном справочнике
 * @param quantity количество бумаг в штуках
 * @param price цена одной бумаги в валюте операции
 * @param amount сумма до вычета комиссии и налога, без знака направления
 * @param commission фактическая комиссия за всю операцию в валюте операции
 * @param appliedCommissionRate применённая ставка в процентах или {@code null} для фиксированной комиссии
 * @param tax налог в валюте операции
 * @param transactionDate момент операции, определяющий её место в журнале
 * @param description комментарий к операции
 */
public record TransactionDto(
    UUID id,
    UUID accountId,
    String type,
    String currency,
    Long instrumentId,
    BigDecimal quantity,
    BigDecimal price,
    BigDecimal amount,
    BigDecimal commission,
    BigDecimal appliedCommissionRate,
    BigDecimal tax,
    Instant transactionDate,
    String description
) {
}
