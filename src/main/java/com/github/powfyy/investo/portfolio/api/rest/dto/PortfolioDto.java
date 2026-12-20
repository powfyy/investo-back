package com.github.powfyy.investo.portfolio.api.rest.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Параметры портфеля и его финансовая цель.
 *
 * @param id идентификатор портфеля
 * @param name название портфеля
 * @param description описание портфеля
 * @param mainCurrency код валюты оценки портфеля
 * @param targetAmount целевая сумма в валюте оценки
 * @param targetDate плановая дата достижения цели
 * @param color цвет в формате {@code #RRGGBB}
 * @param archived признак архивации
 */
public record PortfolioDto(
    UUID id,
    String name,
    String description,
    String mainCurrency,
    BigDecimal targetAmount,
    LocalDate targetDate,
    String color,
    Boolean archived
) {
}
