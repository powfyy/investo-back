package com.github.powfyy.investo.rebalancing.api.dto;

import com.github.powfyy.investo.rebalancing.internal.enumeration.SearchModeType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Деревья позиций по идентификаторам категорий. Поиск использует только {@code selectedCategoryId}.
 * Остальные категории нужны для предварительного просмотра. Остатки включают предполагаемое пополнение.
 * Для покупки или продажи требуется явный бюджет, в том числе с нулевым остатком.
 * Курс задаётся в рублях за единицу валюты. Для RUB курс всегда равен единице.
 */
public record RebalancingProblemDto(
    @NotNull UUID selectedCategoryId,
    @NotEmpty Map<@NotNull UUID, @NotEmpty List<@NotNull @Valid PositionTargetDto>> categories,
    @NotNull Map<@NotNull @Valid BudgetDto, @NotNull @PositiveOrZero BigDecimal> balances,
    @NotNull Map<@NotBlank String, @NotNull @Positive BigDecimal> rubRates,
    @NotNull List<@NotNull @Valid AssetDto> assets,
    boolean allowSelling,
    @NotNull SearchModeType mode
) {
}
