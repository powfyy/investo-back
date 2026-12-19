package com.github.powfyy.investo.portfolio.internal.instrument.entity;

import com.github.powfyy.investo.common.api.AuditedEntity;
import com.github.powfyy.investo.portfolio.internal.instrument.entity.enumeration.InstrumentType;
import com.github.powfyy.investo.portfolio.internal.instrument.entity.enumeration.converter.InstrumentTypeConverter;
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
import lombok.Getter;
import lombok.Setter;

/**
 * Таблица {@code instruments}. Справочник акций, облигаций и фондов.
 */
@Getter
@Setter
@Entity
@Table(name = "instruments")
public class InstrumentEntity extends AuditedEntity {

    /**
     * Внутренний идентификатор инструмента ({@code id}).
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Биржевой тикер ({@code ticker}).
     */
    @Column(name = "ticker", nullable = false, length = 50)
    private String ticker;

    /**
     * Международный идентификатор ценной бумаги ISIN ({@code isin}).
     */
    @Column(name = "isin", length = 12)
    private String isin;

    /**
     * Полное название инструмента ({@code name}).
     */
    @Column(name = "name", nullable = false, length = 500)
    private String name;

    /**
     * Краткое название инструмента ({@code short_name}).
     */
    @Column(name = "short_name", length = 255)
    private String shortName;

    /**
     * Вид инструмента ({@code type}).
     */
    @Convert(converter = InstrumentTypeConverter.class)
    @Column(name = "type", nullable = false)
    private InstrumentType type;

    /**
     * Валюта инструмента, которая может отличаться от валюты торгов ({@code currency}).
     */
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    /**
     * Эмитент бумаги, если известен ({@code issuer_id}).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "issuer_id")
    private IssuerEntity issuer;

    /**
     * Активен ли инструмент в справочнике ({@code active}).
     */
    @Column(name = "active", nullable = false)
    private boolean active = true;
}
