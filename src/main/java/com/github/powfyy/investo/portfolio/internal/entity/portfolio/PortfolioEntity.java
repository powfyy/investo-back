package com.github.powfyy.investo.portfolio.internal.entity.portfolio;

import com.github.powfyy.investo.common.api.AuditedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import lombok.Getter;
import lombok.Setter;

/**
 * Таблица {@code portfolios}. Инвестиционные портфели пользователей и их финансовые цели.
 */
@Getter
@Setter
@Entity
@Table(name = "portfolios")
public class PortfolioEntity extends AuditedEntity {

    /**
     * Идентификатор портфеля ({@code id}).
     */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * Идентификатор владельца портфеля ({@code owner_id}).
     */
    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    /**
     * Название портфеля ({@code name}).
     */
    @Column(name = "name", nullable = false, length = 255)
    private String name;

    /**
     * Описание портфеля ({@code description}).
     */
    @Column(name = "description", columnDefinition = "text")
    private String description;

    /**
     * Основная валюта оценки портфеля ({@code main_currency}).
     */
    @Column(name = "main_currency", nullable = false, length = 3)
    private String mainCurrency = "RUB";

    /**
     * Целевая стоимость в основной валюте ({@code target_amount}).
     */
    @Column(name = "target_amount", precision = 24, scale = 8)
    private BigDecimal targetAmount;

    /**
     * Плановая дата достижения цели ({@code target_date}).
     */
    @Column(name = "target_date")
    private LocalDate targetDate;

    /**
     * Цвет портфеля в интерфейсе в формате #RRGGBB ({@code color}).
     */
    @Column(name = "color", length = 7)
    private String color;

    /**
     * Перенесён ли портфель в архив ({@code archived}).
     */
    @Column(name = "archived", nullable = false)
    private boolean archived = false;
}
