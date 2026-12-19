package com.github.powfyy.investo.portfolio.internal.instrument.entity;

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

import lombok.Getter;
import lombok.Setter;

/**
 * Таблица {@code instrument_price_history}. Дневные итоги торгов по каждому листингу.
 */
@Getter
@Setter
@Entity
@Table(name = "instrument_price_history",
    uniqueConstraints = @UniqueConstraint(columnNames = {"listing_id", "trade_date"}))
public class InstrumentPriceHistoryEntity extends AuditedEntity {

    /**
     * Идентификатор дневной записи ({@code id}).
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Инструмент и режим торгов, для которых собраны данные ({@code listing_id}).
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "listing_id", nullable = false)
    private InstrumentListingEntity listing;

    /**
     * Торговая дата ({@code trade_date}).
     */
    @Column(name = "trade_date", nullable = false)
    private LocalDate tradeDate;

    /**
     * Цена открытия ({@code open_price}).
     */
    @Column(name = "open_price", precision = 24, scale = 10)
    private BigDecimal openPrice;

    /**
     * Максимальная цена за день ({@code high_price}).
     */
    @Column(name = "high_price", precision = 24, scale = 10)
    private BigDecimal highPrice;

    /**
     * Минимальная цена за день ({@code low_price}).
     */
    @Column(name = "low_price", precision = 24, scale = 10)
    private BigDecimal lowPrice;

    /**
     * Цена закрытия ({@code close_price}).
     */
    @Column(name = "close_price", nullable = false, precision = 24, scale = 10)
    private BigDecimal closePrice;

    /**
     * Объём торгов в единицах инструмента ({@code volume}).
     */
    @Column(name = "volume", precision = 30, scale = 8)
    private BigDecimal volume;

    /**
     * Денежный оборот за день ({@code turnover}).
     */
    @Column(name = "turnover", precision = 30, scale = 8)
    private BigDecimal turnover;

    /**
     * Накопленный купонный доход на одну облигацию на дату торгов ({@code accrued_interest}).
     */
    @Column(name = "accrued_interest", precision = 24, scale = 8)
    private BigDecimal accruedInterest;

    /**
     * Номинал одной облигации на дату торгов ({@code face_value}).
     */
    @Column(name = "face_value", precision = 24, scale = 8)
    private BigDecimal faceValue;
}
