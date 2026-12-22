package com.github.powfyy.investo.rebalancing.api.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/**
 * Доля инструмента внутри позиции. Ноль задаёт явную цель, {@code null} оставляет
 * инструмент в общей группе со свободным распределением остатка.
 */
public record InstrumentTargetDto(
    @Positive long instrumentId,
    @PositiveOrZero @DecimalMax("1") BigDecimal targetShare
) {
}
