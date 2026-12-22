package com.github.powfyy.investo.portfolio.internal.entity.portfolio;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.util.UUID;

/** Назначение всего объёма инструмента со всех счетов одной позиции. */
@Embeddable
public record CategoryInstrument(
    @Column(name = "position_id", nullable = false) UUID positionId,
    @Column(name = "instrument_id", nullable = false) Long instrumentId,
    @Column(name = "target_share", precision = 9, scale = 8) BigDecimal targetShare
) {
}
