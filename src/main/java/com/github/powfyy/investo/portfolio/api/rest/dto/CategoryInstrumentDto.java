package com.github.powfyy.investo.portfolio.api.rest.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/** Цель внутри позиции. Инструменты без цели совместно получают оставшуюся долю. */
public record CategoryInstrumentDto(
    @NotNull @Positive Long instrumentId,
    @PositiveOrZero @DecimalMax("1") @Digits(integer = 1, fraction = 8) BigDecimal targetShare
) {
}
