package com.github.powfyy.investo.portfolio.api.rest.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import org.openapitools.jackson.nullable.JsonNullable;

/**
 * Частичное изменение портфеля. Пропущенные поля сохраняют значения.
 * Явный {@code null} очищает описание, сумму цели, дату цели или цвет.
 */
@Getter
public class PortfolioPatchDto {

    /**
     * Название портфеля.
     */
    @NotBlank @Size(max = 255)
    private JsonNullable<String> name = JsonNullable.undefined();

    /**
     * Описание портфеля.
     */
    private JsonNullable<String> description = JsonNullable.undefined();

    /**
     * Код валюты оценки портфеля.
     */
    @NotBlank @Size(min = 3, max = 3)
    private JsonNullable<String> mainCurrency = JsonNullable.undefined();

    /**
     * Целевая сумма в валюте оценки.
     */
    @Positive @Digits(integer = 16, fraction = 8)
    private JsonNullable<BigDecimal> targetAmount = JsonNullable.undefined();

    /**
     * Плановая дата достижения цели.
     */
    private JsonNullable<LocalDate> targetDate = JsonNullable.undefined();

    /**
     * Цвет в формате {@code #rrggbb}.
     */
    @Pattern(regexp = "#[0-9a-fA-F]{6}")
    private JsonNullable<String> color = JsonNullable.undefined();

    /**
     * Признак архивации.
     */
    @NotNull
    private JsonNullable<Boolean> archived = JsonNullable.undefined();

    public void setName(String value) {
        name = JsonNullable.of(value);
    }

    public void setDescription(String value) {
        description = JsonNullable.of(value);
    }

    public void setMainCurrency(String value) {
        mainCurrency = JsonNullable.of(value);
    }

    public void setTargetAmount(BigDecimal value) {
        targetAmount = JsonNullable.of(value);
    }

    public void setTargetDate(LocalDate value) {
        targetDate = JsonNullable.of(value);
    }

    public void setColor(String value) {
        color = JsonNullable.of(value);
    }

    public void setArchived(Boolean value) {
        archived = JsonNullable.of(value);
    }
}
