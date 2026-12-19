package com.github.powfyy.investo.portfolio.internal.instrument.entity;

import com.github.powfyy.investo.common.api.AuditedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.Getter;
import lombok.Setter;

/**
 * Таблица {@code currency_rate_history}. Курс валютной пары на дату по данным конкретного источника.
 */
@Getter
@Setter
@Entity
@Table(name = "currency_rate_history",
    uniqueConstraints = @UniqueConstraint(columnNames = {"base_currency", "quote_currency", "rate_date", "source"}))
public class CurrencyRateHistoryEntity extends AuditedEntity {

    /**
     * Идентификатор записи курса ({@code id}).
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Код базовой валюты ({@code base_currency}).
     */
    @Column(name = "base_currency", nullable = false, length = 3)
    private String baseCurrency;

    /**
     * Код валюты котировки ({@code quote_currency}).
     */
    @Column(name = "quote_currency", nullable = false, length = 3)
    private String quoteCurrency;

    /**
     * Количество единиц валюты котировки за единицу базовой валюты ({@code rate}).
     */
    @Column(name = "rate", nullable = false, precision = 24, scale = 10)
    private BigDecimal rate;

    /**
     * Дата действия курса ({@code rate_date}).
     */
    @Column(name = "rate_date", nullable = false)
    private LocalDate rateDate;

    /**
     * Источник курса ({@code source}).
     */
    @Column(name = "source", nullable = false, length = 30)
    private String source;
}
