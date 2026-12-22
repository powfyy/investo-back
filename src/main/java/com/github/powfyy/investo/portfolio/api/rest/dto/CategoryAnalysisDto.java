package com.github.powfyy.investo.portfolio.api.rest.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Оценка в рублях. Деньги и неклассифицированные бумаги входят в стоимость портфеля. */
public record CategoryAnalysisDto(
    UUID categoryId,
    BigDecimal portfolioValueRub,
    BigDecimal cashValueRub,
    List<Long> unassignedInstrumentIds,
    List<PositionAnalysisDto> positions
) {
}
