package com.github.powfyy.investo.portfolio.api.rest.dto;

/**
 * Карточка инструмента из локального справочника.
 *
 * @param id идентификатор инструмента
 * @param ticker биржевой тикер
 * @param isin международный идентификатор бумаги, если известен
 * @param name полное название инструмента
 * @param type тип инструмента
 * @param currency код валюты инструмента
 */
public record InstrumentDto(Long id, String ticker, String isin, String name, String type, String currency) {
}
