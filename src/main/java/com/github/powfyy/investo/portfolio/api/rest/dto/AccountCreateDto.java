package com.github.powfyy.investo.portfolio.api.rest.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/**
 * Параметры нового счёта. Деньги и бумаги поступают на него через операции.
 *
 * @param name название счёта
 * @param broker название брокера, если указано
 * @param commissionRate ставка для расчёта комиссии при покупке и продаже в процентах от суммы сделки, например 0.3 для 0,3 %
 */
public record AccountCreateDto(
    @NotBlank @Size(max = 255) String name,
    @Size(max = 255) String broker,
    @PositiveOrZero @Max(100) @Digits(integer = 3, fraction = 8) BigDecimal commissionRate
) {
}
