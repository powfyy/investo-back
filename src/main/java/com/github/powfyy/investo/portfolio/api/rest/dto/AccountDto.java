package com.github.powfyy.investo.portfolio.api.rest.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Счёт внутри портфеля. Изменение тарифа не влияет на комиссии уже проведённых операций.
 *
 * @param id идентификатор счёта
 * @param name название счёта
 * @param broker название брокера, если указано
 * @param commissionRate ставка для расчёта комиссии при покупке и продаже в процентах от суммы сделки, например 0.3 для 0,3 %
 * @param archived признак архивации
 */
public record AccountDto(
    UUID id,
    String name,
    String broker,
    BigDecimal commissionRate,
    Boolean archived
) {
}
