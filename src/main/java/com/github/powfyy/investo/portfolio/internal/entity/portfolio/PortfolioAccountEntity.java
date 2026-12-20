package com.github.powfyy.investo.portfolio.internal.entity.portfolio;

import com.github.powfyy.investo.common.api.AuditedEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Таблица {@code portfolio_accounts}
 */
@Getter
@Setter
@Entity
@Table(name = "portfolio_accounts")
public class PortfolioAccountEntity extends AuditedEntity {

    /**
     * Идентификатор счёта ({@code id}).
     */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * Портфель, которому принадлежит счёт ({@code portfolio_id}).
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "portfolio_id", nullable = false)
    private PortfolioEntity portfolio;

    /**
     * Название счёта в интерфейсе ({@code name}).
     */
    @Column(nullable = false)
    private String name;

    /**
     * Название брокера, если оно указано ({@code broker}).
     */
    private String broker;

    /**
     * Ставка комиссии в процентах от суммы сделки ({@code commission_rate}).
     * Фактическая комиссия хранится в операции.
     */
    @Column(name = "commission_rate", precision = 11, scale = 8)
    private BigDecimal commissionRate;

    /**
     * Архивный счёт доступен для просмотра. Изменение журнала заблокировано ({@code archived}).
     */
    private boolean archived;
}
