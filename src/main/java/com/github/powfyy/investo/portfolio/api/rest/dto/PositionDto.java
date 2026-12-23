package com.github.powfyy.investo.portfolio.api.rest.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Позиция одного счёта. Одинаковые бумаги на разных счетах возвращаются отдельными строками.
 *
 * @param accountId идентификатор счёта
 * @param instrumentId идентификатор инструмента в локальном справочнике
 * @param ticker биржевой тикер
 * @param isin международный идентификатор бумаги, если известен
 * @param name полное название инструмента
 * @param type тип инструмента, как в {@link InstrumentDto}
 * @param currency код валюты инструмента
 * @param quantity количество бумаг в штуках
 * @param averagePurchasePrice средняя цена приобретения одной бумаги с учётом комиссии
 * @param costBasis себестоимость оставшихся бумаг в валюте инструмента
 */
public record PositionDto(
    UUID accountId,
    Long instrumentId,
    String ticker,
    String isin,
    String name,
    String type,
    String currency,
    BigDecimal quantity,
    BigDecimal averagePurchasePrice,
    BigDecimal costBasis
) {
}
