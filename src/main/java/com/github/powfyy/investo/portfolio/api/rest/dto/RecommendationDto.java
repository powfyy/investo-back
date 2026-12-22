package com.github.powfyy.investo.portfolio.api.rest.dto;

import com.github.powfyy.investo.rebalancing.api.SearchModeType;
import com.github.powfyy.investo.rebalancing.api.dto.CategoryImpactDto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Прогноз без учёта налогов и комиссий. Пустые категории перечисляются отдельно. */
public record RecommendationDto(
    UUID selectedCategoryId,
    SearchModeType mode,
    List<RecommendedTradeDto> trades,
    List<CashDto> remainingCash,
    Map<UUID, CategoryImpactDto> categoryImpacts,
    List<UUID> emptyCategoryIds
) {
}
