package com.github.powfyy.investo.portfolio.internal.entity.instrument;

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

import lombok.Getter;
import lombok.Setter;

/**
 * Таблица {@code instrument_listings}. Параметры торгов инструментом на бирже в конкретном режиме.
 */
@Getter
@Setter
@Entity
@Table(name = "instrument_listings",
    uniqueConstraints = @UniqueConstraint(columnNames = {"exchange", "engine", "market", "board_id", "sec_id"}))
public class InstrumentListingEntity extends AuditedEntity {

    /**
     * Идентификатор листинга ({@code id}).
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Инструмент, допущенный к торгам ({@code instrument_id}).
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "instrument_id", nullable = false)
    private InstrumentEntity instrument;

    /**
     * Код биржи ({@code exchange}).
     */
    @Column(name = "exchange", nullable = false, length = 30)
    private String exchange;

    /**
     * Код инструмента в системе биржи (SECID) ({@code sec_id}).
     */
    @Column(name = "sec_id", nullable = false, length = 50)
    private String secId;

    /**
     * Код торговой системы MOEX ISS ({@code engine}).
     */
    @Column(name = "engine", nullable = false, length = 50)
    private String engine;

    /**
     * Код рынка внутри торговой системы ({@code market}).
     */
    @Column(name = "market", nullable = false, length = 50)
    private String market;

    /**
     * Код режима торгов (BOARDID) ({@code board_id}).
     */
    @Column(name = "board_id", nullable = false, length = 20)
    private String boardId;

    /**
     * Валюта торгов в данном режиме ({@code trading_currency}).
     */
    @Column(name = "trading_currency", nullable = false, length = 3)
    private String tradingCurrency;

    /**
     * Количество единиц инструмента в одном лоте ({@code lot_size}).
     */
    @Column(name = "lot_size", nullable = false, precision = 24, scale = 8)
    private BigDecimal lotSize;

    /**
     * Минимальный шаг изменения цены ({@code min_price_step}).
     */
    @Column(name = "min_price_step", precision = 24, scale = 10)
    private BigDecimal minPriceStep;

    /**
     * Выбран ли режим основным для инструмента ({@code is_primary}).
     */
    @Column(name = "is_primary", nullable = false)
    private boolean isPrimary = false;

    /**
     * Доступны ли торги инструментом в этом режиме ({@code active}).
     */
    @Column(name = "active", nullable = false)
    private boolean active = true;
}
