package com.github.powfyy.investo.portfolio.api.rest.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Оценка одного счёта или всего портфеля в выбранной валюте.
 * Если для расчёта показателя не хватает данных, его значение и общий итог равны {@code null}.
 *
 * @param currency код валюты оценки портфеля
 * @param cashValue оценка денежных остатков
 * @param assetsValue оценка ценных бумаг
 * @param totalValue сумма оценок денег и бумаг, если доступны обе
 * @param missingRates коды валют, для которых отсутствует курс к рублю
 * @param missingQuotes идентификаторы инструментов, для которых недостаточно данных о цене
 */
public record SummaryDto(
    String currency,
    BigDecimal cashValue,
    BigDecimal assetsValue,
    BigDecimal totalValue,
    List<String> missingRates,
    List<Long> missingQuotes
) {
}
