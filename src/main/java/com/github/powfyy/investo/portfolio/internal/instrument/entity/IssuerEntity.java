package com.github.powfyy.investo.portfolio.internal.instrument.entity;

import com.github.powfyy.investo.common.api.AuditedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * Таблица {@code issuers}. Справочник эмитентов ценных бумаг.
 */
@Getter
@Setter
@Entity
@Table(name = "issuers")
public class IssuerEntity extends AuditedEntity {

    /**
     * Идентификатор эмитента ({@code id}).
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Полное наименование эмитента ({@code name}).
     */
    @Column(name = "name", nullable = false, length = 500)
    private String name;

    /**
     * Сокращённое наименование ({@code short_name}).
     */
    @Column(name = "short_name", length = 255)
    private String shortName;

    /**
     * Идентификационный номер налогоплательщика ({@code inn}).
     */
    @Column(name = "inn", length = 12)
    private String inn;

    /**
     * Двухбуквенный код страны эмитента ({@code country}).
     */
    @Column(name = "country", length = 2)
    private String country;

    /**
     * Сектор экономики эмитента ({@code sector}).
     */
    @Column(name = "sector", length = 100)
    private String sector;

    /**
     * Адрес логотипа эмитента ({@code logo_url}).
     */
    @Column(name = "logo_url", columnDefinition = "text")
    private String logoUrl;
}
