package com.github.powfyy.investo.portfolio.api.rest.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Для новой позиции клиент создаёт UUID. Корневые позиции имеют parentId = null.
 * Цель и допустимое отклонение задаются относительно родителя, 0.05 означает 5%.
 * Для папки передаётся пустой список инструментов.
 */
public record CategoryPositionDto(
    @NotNull UUID id,
    UUID parentId,
    @NotBlank @Size(max = 255) String name,
    @NotNull @PositiveOrZero @DecimalMax("1") @Digits(integer = 1, fraction = 8) BigDecimal targetShare,
    @NotNull @PositiveOrZero @DecimalMax("1") @Digits(integer = 1, fraction = 8) BigDecimal tolerance,
    @NotNull List<@NotNull @Valid CategoryInstrumentDto> instruments
) {
}
