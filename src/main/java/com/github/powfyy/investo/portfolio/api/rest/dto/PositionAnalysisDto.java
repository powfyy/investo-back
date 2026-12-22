package com.github.powfyy.investo.portfolio.api.rest.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Доли относительно родителя. Отклонение равно фактической доле минус цель.
 * При нулевой базе фактическая доля, отклонение и признак превышения порога равны null.
 */
public record PositionAnalysisDto(
    UUID id,
    UUID parentId,
    String name,
    BigDecimal valueRub,
    BigDecimal targetShare,
    BigDecimal actualShare,
    BigDecimal deviation,
    BigDecimal tolerance,
    Boolean outsideTolerance,
    List<InstrumentAnalysisDto> instruments
) {
}
