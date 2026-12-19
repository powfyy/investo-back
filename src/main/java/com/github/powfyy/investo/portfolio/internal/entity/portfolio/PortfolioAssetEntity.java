package com.github.powfyy.investo.portfolio.internal.entity.portfolio;

import com.github.powfyy.investo.common.api.AuditedEntity;
import com.github.powfyy.investo.portfolio.internal.entity.instrument.InstrumentEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.util.UUID;

import lombok.Getter;
import lombok.Setter;

/**
 * Таблица {@code portfolio_assets}. Текущая позиция по одному инструменту в портфеле, рассчитанная из операций.
 */
@Getter
@Setter
@Entity
@Table(name = "portfolio_assets",
    uniqueConstraints = @UniqueConstraint(columnNames = {"portfolio_id", "instrument_id"}))
public class PortfolioAssetEntity extends AuditedEntity {

    /**
     * Идентификатор позиции ({@code id}).
     */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * Портфель, которому принадлежит позиция ({@code portfolio_id}).
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "portfolio_id", nullable = false)
    private PortfolioEntity portfolio;

    /**
     * Бумага в составе портфеля ({@code instrument_id}).
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "instrument_id", nullable = false)
    private InstrumentEntity instrument;

    /**
     * Остаток бумаг в штуках ({@code quantity}).
     */
    @Column(name = "quantity", nullable = false, precision = 24, scale = 8)
    private BigDecimal quantity;

    /**
     * Средняя цена приобретения одной бумаги ({@code average_purchase_price}).
     */
    @Column(name = "average_purchase_price", nullable = false, precision = 24, scale = 10)
    private BigDecimal averagePurchasePrice;

    /**
     * Себестоимость оставшихся бумаг ({@code cost_basis}).
     */
    @Column(name = "cost_basis", nullable = false, precision = 24, scale = 8)
    private BigDecimal costBasis;

    /**
     * Версия записи для оптимистической блокировки ({@code version}).
     */
    @Version
    private long version;
}
