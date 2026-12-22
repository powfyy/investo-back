package com.github.powfyy.investo.rebalancing.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Отклонение — сумма абсолютных отклонений от целей в долях всего портфеля.
 * Инструменты без индивидуальных целей внутри одной позиции оцениваются вместе.
 */
public record RebalancingResultDto(
    List<TradeDto> trades,
    Map<BudgetDto, BigDecimal> remainingCash,
    UUID selectedCategoryId,
    Map<UUID, CategoryImpactDto> categoryImpacts
) {
    /** Отклонение выбранной категории до сделок. */
    public BigDecimal deviationBefore() {
        return categoryImpacts.get(selectedCategoryId).deviationBefore();
    }

    /** Отклонение выбранной категории после сделок. */
    public BigDecimal deviationAfter() {
        return categoryImpacts.get(selectedCategoryId).deviationAfter();
    }
}
