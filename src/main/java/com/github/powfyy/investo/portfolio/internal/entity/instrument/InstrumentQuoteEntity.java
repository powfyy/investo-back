package com.github.powfyy.investo.portfolio.internal.entity.instrument;

import com.github.powfyy.investo.common.api.AuditedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

import lombok.Getter;
import lombok.Setter;

/**
 * Таблица {@code instrument_quotes}. Последняя доступная котировка для каждого листинга.
 */
@Getter
@Setter
@Entity
@Table(name = "instrument_quotes")
public class InstrumentQuoteEntity extends AuditedEntity {

    /**
     * Идентификатор листинга, служащий ключом котировки ({@code listing_id}).
     */
    @Id
    @Column(name = "listing_id")
    private Long id;

    /**
     * Инструмент и режим торгов, к которым относится котировка ({@code listing_id}).
     */
    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "listing_id", nullable = false)
    private InstrumentListingEntity listing;

    /**
     * Цена последней сделки ({@code last_price}).
     */
    @Column(name = "last_price", precision = 24, scale = 10)
    private BigDecimal lastPrice;

    /**
     * Цена закрытия предыдущего торгового дня ({@code previous_close_price}).
     */
    @Column(name = "previous_close_price", precision = 24, scale = 10)
    private BigDecimal previousClosePrice;

    /**
     * Лучшая цена спроса ({@code bid}).
     */
    @Column(name = "bid", precision = 24, scale = 10)
    private BigDecimal bid;

    /**
     * Лучшая цена предложения ({@code ask}).
     */
    @Column(name = "ask", precision = 24, scale = 10)
    private BigDecimal ask;

    /**
     * Текущий накопленный купонный доход на одну облигацию ({@code accrued_interest}).
     */
    @Column(name = "accrued_interest", precision = 24, scale = 8)
    private BigDecimal accruedInterest;

    /**
     * Текущий номинал одной облигации ({@code face_value}).
     */
    @Column(name = "face_value", precision = 24, scale = 8)
    private BigDecimal faceValue;

    /**
     * Время котировки по данным источника ({@code quote_time}).
     */
    @Column(name = "quote_time", nullable = false)
    private Instant quoteTime;
}
