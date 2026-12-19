package com.github.powfyy.investo.portfolio.internal.instrument.entity;

import com.github.powfyy.investo.common.api.AuditedEntity;
import com.github.powfyy.investo.portfolio.internal.instrument.entity.enumeration.DividendStatus;
import com.github.powfyy.investo.portfolio.internal.instrument.entity.enumeration.converter.DividendStatusConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.Getter;
import lombok.Setter;

/**
 * Таблица {@code instrument_dividends}. Сведения о дивидендах по бумаге без привязки к поступлениям на счёт инвестора.
 */
@Getter
@Setter
@Entity
@Table(name = "instrument_dividends")
public class InstrumentDividendEntity extends AuditedEntity {

    /**
     * Идентификатор записи о дивидендах ({@code id}).
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Бумага, по которой выплачиваются дивиденды ({@code instrument_id}).
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "instrument_id", nullable = false)
    private InstrumentEntity instrument;

    /**
     * Сумма дивидендов на одну акцию ({@code amount_per_share}).
     */
    @Column(name = "amount_per_share", nullable = false, precision = 24, scale = 10)
    private BigDecimal amountPerShare;

    /**
     * Валюта выплаты ({@code currency}).
     */
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    /**
     * Дата фиксации реестра получателей ({@code record_date}).
     */
    @Column(name = "record_date")
    private LocalDate recordDate;

    /**
     * Первый торговый день, когда покупка уже не даёт права на эту выплату ({@code ex_dividend_date}).
     */
    @Column(name = "ex_dividend_date")
    private LocalDate exDividendDate;

    /**
     * Дата выплаты дивидендов ({@code payment_date}).
     */
    @Column(name = "payment_date")
    private LocalDate paymentDate;

    /**
     * Статус выплаты от прогноза до выплаты или отмены ({@code status}).
     */
    @Convert(converter = DividendStatusConverter.class)
    @Column(name = "status", nullable = false)
    private DividendStatus status;

    /**
     * Источник сведений о дивидендах ({@code source}).
     */
    @Column(name = "source", nullable = false, length = 30)
    private String source;
}
