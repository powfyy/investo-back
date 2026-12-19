package com.github.powfyy.investo.portfolio.internal.instrument.entity;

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
import java.time.LocalDate;

import lombok.Getter;
import lombok.Setter;

/**
 * Таблица {@code bond_details}. Параметры выпуска облигаций.
 */
@Getter
@Setter
@Entity
@Table(name = "bond_details")
public class BondDetailsEntity extends AuditedEntity {

    /**
     * Идентификатор инструмента, общий для обеих записей ({@code instrument_id}).
     */
    @Id
    @Column(name = "instrument_id")
    private Long id;

    /**
     * Облигация, к которой относятся параметры выпуска ({@code instrument_id}).
     */
    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "instrument_id", nullable = false)
    private InstrumentEntity instrument;

    /**
     * Первоначальный номинал одной облигации ({@code initial_face_value}).
     */
    @Column(name = "initial_face_value", nullable = false, precision = 24, scale = 8)
    private BigDecimal initialFaceValue;

    /**
     * Непогашенная часть номинала одной облигации ({@code current_face_value}).
     */
    @Column(name = "current_face_value", nullable = false, precision = 24, scale = 8)
    private BigDecimal currentFaceValue;

    /**
     * Валюта номинала ({@code face_currency}).
     */
    @Column(name = "face_currency", nullable = false, length = 3)
    private String faceCurrency;

    /**
     * Дата выпуска ({@code issue_date}).
     */
    @Column(name = "issue_date")
    private LocalDate issueDate;

    /**
     * Дата окончательного погашения, если она установлена ({@code maturity_date}).
     */
    @Column(name = "maturity_date")
    private LocalDate maturityDate;

    /**
     * Годовая ставка купона в процентах ({@code coupon_rate}).
     */
    @Column(name = "coupon_rate", precision = 18, scale = 10)
    private BigDecimal couponRate;

    /**
     * Число купонных выплат в год ({@code coupon_frequency}).
     */
    @Column(name = "coupon_frequency")
    private Integer couponFrequency;

    /**
     * Тип купона, например фиксированный или плавающий ({@code coupon_type}).
     */
    @Column(name = "coupon_type", length = 30)
    private String couponType;

    /**
     * Предусмотрено ли частичное погашение номинала ({@code amortizable}).
     */
    @Column(name = "amortizable", nullable = false)
    private boolean amortizable = false;

    /**
     * Является ли облигация бессрочной ({@code perpetual}).
     */
    @Column(name = "perpetual", nullable = false)
    private boolean perpetual = false;
}
