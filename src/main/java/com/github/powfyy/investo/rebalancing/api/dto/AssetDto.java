package com.github.powfyy.investo.rebalancing.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/**
 * Инструмент на счёте с выбранным режимом торгов. Цена за единицу в валюте бюджета.
 * Нулевое количество допускает новую покупку. Недоступные для сделок позиции участвуют в оценке.
 */
public record AssetDto(
    @NotNull @Valid BudgetDto budget,
    @Positive long instrumentId,
    @Positive long listingId,
    @NotNull @PositiveOrZero BigDecimal quantity,
    @NotNull @Positive BigDecimal lotSize,
    @NotNull @Positive BigDecimal price,
    boolean tradable
) {
}
