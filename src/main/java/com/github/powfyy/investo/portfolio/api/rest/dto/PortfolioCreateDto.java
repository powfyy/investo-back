package com.github.powfyy.investo.portfolio.api.rest.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Параметры нового портфеля. Вместе с портфелем создаётся счёт «Основной».
 *
 * @param name название портфеля
 * @param description описание портфеля
 * @param mainCurrency код валюты оценки, по умолчанию {@code RUB}
 * @param targetAmount целевая сумма в валюте оценки
 * @param targetDate плановая дата достижения цели
 * @param color цвет в формате {@code #RRGGBB}
 */
public record PortfolioCreateDto(
    @NotBlank @Size(max = 255) String name,
    String description,
    @Size(min = 3, max = 3) String mainCurrency,
    @Positive @Digits(integer = 16, fraction = 8) BigDecimal targetAmount,
    LocalDate targetDate,
    @Pattern(regexp = "#[0-9a-fA-F]{6}") String color
) {
}
