package com.github.powfyy.investo.portfolio.api.rest.dto;

import com.github.powfyy.investo.rebalancing.api.SearchModeType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Без accountId разрешены сделки на всех активных счетах. Пополнение требует счёт и валюту.
 * Сумма добавляется только на время расчёта. По умолчанию продажи запрещены.
 */
public record RecommendationRequestDto(
    @NotNull UUID selectedCategoryId,
    SearchModeType mode,
    Boolean allowSelling,
    UUID accountId,
    @PositiveOrZero @Digits(integer = 16, fraction = 8) BigDecimal additionalFunds,
    @Pattern(regexp = "[A-Z]{3}") String currency
) {
    public RecommendationRequestDto {
        allowSelling = Boolean.TRUE.equals(allowSelling);
        if (mode == null) {
            mode = SearchModeType.ANNEALING;
        }
        if (additionalFunds == null) {
            additionalFunds = BigDecimal.ZERO;
        }
    }

    @AssertTrue(message = "Для пополнения укажите счёт и валюту")
    public boolean isFundingValid() {
        return additionalFunds.signum() == 0 || accountId != null && currency != null;
    }
}
