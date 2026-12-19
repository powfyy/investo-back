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
 * Таблица {@code instrument_coupons}. График купонных выплат по облигациям.
 */
@Getter
@Setter
@Entity
@Table(name = "instrument_coupons",
    uniqueConstraints = @UniqueConstraint(columnNames = {"instrument_id", "coupon_number"}))
public class InstrumentCouponEntity extends AuditedEntity {

    /**
     * Идентификатор купонной выплаты ({@code id}).
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Облигация, по которой начисляется купон ({@code instrument_id}).
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "instrument_id", nullable = false)
    private InstrumentEntity instrument;

    /**
     * Порядковый номер купона в рамках выпуска ({@code coupon_number}).
     */
    @Column(name = "coupon_number", nullable = false)
    private Integer couponNumber;

    /**
     * Годовая ставка в процентах для этого купонного периода ({@code coupon_rate}).
     */
    @Column(name = "coupon_rate", precision = 18, scale = 10)
    private BigDecimal couponRate;

    /**
     * Сумма купона на одну облигацию, если известна ({@code amount}).
     */
    @Column(name = "amount", precision = 24, scale = 8)
    private BigDecimal amount;

    /**
     * Валюта выплаты ({@code currency}).
     */
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    /**
     * Начало купонного периода ({@code start_date}).
     */
    @Column(name = "start_date")
    private LocalDate startDate;

    /**
     * Конец купонного периода ({@code end_date}).
     */
    @Column(name = "end_date")
    private LocalDate endDate;

    /**
     * Дата выплаты купона по графику ({@code payment_date}).
     */
    @Column(name = "payment_date", nullable = false)
    private LocalDate paymentDate;
}
