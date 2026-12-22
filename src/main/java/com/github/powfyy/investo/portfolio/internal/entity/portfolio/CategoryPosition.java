package com.github.powfyy.investo.portfolio.internal.entity.portfolio;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.util.UUID;

/** Узел дерева. Доля и допустимое отклонение заданы в долях единицы. */
@Embeddable
public record CategoryPosition(
    @Column(nullable = false) UUID id,
    @Column(name = "parent_id") UUID parentId,
    @Column(nullable = false) String name,
    @Column(name = "target_share", nullable = false, precision = 9, scale = 8) BigDecimal targetShare,
    @Column(nullable = false, precision = 9, scale = 8) BigDecimal tolerance
) {
}
