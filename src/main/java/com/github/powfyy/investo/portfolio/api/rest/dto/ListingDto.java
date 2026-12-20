package com.github.powfyy.investo.portfolio.api.rest.dto;

import java.math.BigDecimal;

/**
 * Режим торгов, в котором доступен инструмент.
 *
 * @param id идентификатор листинга
 * @param exchange код биржи
 * @param boardId код режима торгов
 * @param secId код бумаги в данном режиме
 * @param tradingCurrency валюта расчётов
 * @param lotSize количество единиц инструмента в одном лоте
 * @param primary признак основного режима торгов
 */
public record ListingDto(Long id, String exchange, String boardId, String secId, String tradingCurrency,
                         BigDecimal lotSize, boolean primary) {
}
