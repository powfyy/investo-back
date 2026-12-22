package com.github.powfyy.investo.rebalancing.api.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Влияние единого плана сделок на одну категорию. Все величины в долях единицы.
 * Изменение равно отклонению после сделок минус исходное. Положительное значение означает ухудшение.
 * Если для части инструментов отсутствует классификация, вместо чисел возвращаются
 * {@code null} и список идентификаторов этих инструментов.
 */
public record CategoryImpactDto(
    BigDecimal deviationBefore,
    BigDecimal deviationAfter,
    BigDecimal change,
    List<Long> missingInstrumentIds
) {
}
