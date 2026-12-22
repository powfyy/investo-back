package com.github.powfyy.investo.portfolio.api.rest.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import lombok.Getter;
import org.openapitools.jackson.nullable.JsonNullable;

/**
 * Частичное изменение счёта. Пропущенные поля сохраняют значения.
 * Явный {@code null} очищает название брокера или ставку комиссии.
 */
@Getter
public class AccountPatchDto {

    /**
     * Название счёта.
     */
    @NotBlank @Size(max = 255)
    private JsonNullable<String> name = JsonNullable.undefined();

    /**
     * Название брокера, если указано.
     */
    @Size(max = 255)
    private JsonNullable<String> broker = JsonNullable.undefined();

    /**
     * Ставка для расчёта комиссии при покупке и продаже в процентах от суммы сделки, например 0.3 для 0,3 %.
     */
    @PositiveOrZero @Max(100) @Digits(integer = 3, fraction = 8)
    private JsonNullable<BigDecimal> commissionRate = JsonNullable.undefined();

    /**
     * Признак архивации.
     */
    @NotNull
    private JsonNullable<Boolean> archived = JsonNullable.undefined();

    public void setName(String value) {
        name = JsonNullable.of(value);
    }

    public void setBroker(String value) {
        broker = JsonNullable.of(value);
    }

    public void setCommissionRate(BigDecimal value) {
        commissionRate = JsonNullable.of(value);
    }

    public void setArchived(Boolean value) {
        archived = JsonNullable.of(value);
    }
}
