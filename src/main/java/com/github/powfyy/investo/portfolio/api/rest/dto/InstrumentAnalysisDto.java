package com.github.powfyy.investo.portfolio.api.rest.dto;

import java.math.BigDecimal;

/** Доли в позиции по всем счетам. Без индивидуальной цели отклонение равно null. */
public record InstrumentAnalysisDto(
    long instrumentId,
    BigDecimal valueRub,
    BigDecimal targetShare,
    BigDecimal actualShare,
    BigDecimal deviation
) {
}
