package com.github.powfyy.investo.rebalancing.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Узел выбранной категории. Для корня {@code parentId} равен {@code null}.
 * Доля задаётся относительно родителя, для корня — относительно портфеля.
 * Папка содержит дочерние позиции, конечная позиция — список инструментов.
 */
public record PositionTargetDto(
    @NotNull UUID id,
    UUID parentId,
    @NotNull @PositiveOrZero @DecimalMax("1") BigDecimal targetShare,
    @NotNull List<@NotNull @Valid InstrumentTargetDto> instruments
) {
}
