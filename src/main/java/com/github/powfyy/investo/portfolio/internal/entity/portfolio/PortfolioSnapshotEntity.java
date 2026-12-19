package com.github.powfyy.investo.portfolio.internal.entity.portfolio;

import com.github.powfyy.investo.common.api.AuditedEntity;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import lombok.Getter;
import lombok.Setter;

/**
 * Таблица {@code portfolio_snapshots}. Показатели портфеля на выбранную дату в единой валюте оценки.
 */
@Getter
@Setter
@Entity
@Table(name = "portfolio_snapshots",
    uniqueConstraints = @UniqueConstraint(columnNames = {"portfolio_id", "snapshot_date"}))
public class PortfolioSnapshotEntity extends AuditedEntity {

    /**
     * Идентификатор снимка ({@code id}).
     */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * Портфель, для которого рассчитаны показатели ({@code portfolio_id}).
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "portfolio_id", nullable = false)
    private PortfolioEntity portfolio;

    /**
     * Дата оценки портфеля ({@code snapshot_date}).
     */
    @Column(name = "snapshot_date", nullable = false)
    private LocalDate snapshotDate;

    /**
     * Валюта всех денежных показателей снимка ({@code currency}).
     */
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    /**
     * Суммарная стоимость бумаг и денежных остатков ({@code total_value}).
     */
    @Column(name = "total_value", nullable = false, precision = 24, scale = 8)
    private BigDecimal totalValue;

    /**
     * Рыночная стоимость ценных бумаг ({@code assets_value}).
     */
    @Column(name = "assets_value", nullable = false, precision = 24, scale = 8)
    private BigDecimal assetsValue;

    /**
     * Стоимость денежных остатков во всех валютах после пересчёта ({@code cash_value}).
     */
    @Column(name = "cash_value", nullable = false, precision = 24, scale = 8)
    private BigDecimal cashValue;

    /**
     * Сумма пополнений по дату снимка ({@code total_deposits}).
     */
    @Column(name = "total_deposits", nullable = false, precision = 24, scale = 8)
    private BigDecimal totalDeposits;

    /**
     * Сумма выводов по дату снимка ({@code total_withdrawals}).
     */
    @Column(name = "total_withdrawals", nullable = false, precision = 24, scale = 8)
    private BigDecimal totalWithdrawals;

    /**
     * Чистые вложения с учётом притоков и оттоков средств ({@code net_contributions}).
     */
    @Column(name = "net_contributions", nullable = false, precision = 24, scale = 8)
    private BigDecimal netContributions;

    /**
     * Финансовый результат по закрытым позициям и проданным частям позиций ({@code realized_profit}).
     */
    @Column(name = "realized_profit", nullable = false, precision = 24, scale = 8)
    private BigDecimal realizedProfit;

    /**
     * Результат переоценки открытых позиций ({@code unrealized_profit}).
     */
    @Column(name = "unrealized_profit", nullable = false, precision = 24, scale = 8)
    private BigDecimal unrealizedProfit;

    /**
     * Дивиденды, полученные по дату снимка ({@code total_dividends}).
     */
    @Column(name = "total_dividends", nullable = false, precision = 24, scale = 8)
    private BigDecimal totalDividends;

    /**
     * Купоны, полученные по дату снимка ({@code total_coupons}).
     */
    @Column(name = "total_coupons", nullable = false, precision = 24, scale = 8)
    private BigDecimal totalCoupons;

    /**
     * Сумма уплаченных комиссий ({@code total_commissions}).
     */
    @Column(name = "total_commissions", nullable = false, precision = 24, scale = 8)
    private BigDecimal totalCommissions;

    /**
     * Сумма удержанных налогов ({@code total_taxes}).
     */
    @Column(name = "total_taxes", nullable = false, precision = 24, scale = 8)
    private BigDecimal totalTaxes;

    /**
     * Доходность за день ({@code daily_return}).
     */
    @Column(name = "daily_return", precision = 18, scale = 10)
    private BigDecimal dailyReturn;

    /**
     * Накопленная доходность, взвешенная по времени (TWR) ({@code cumulative_twr}).
     */
    @Column(name = "cumulative_twr", precision = 18, scale = 10)
    private BigDecimal cumulativeTwr;
}
