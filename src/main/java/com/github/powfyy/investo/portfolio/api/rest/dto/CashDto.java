package com.github.powfyy.investo.portfolio.api.rest.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Денежный остаток одного счёта в одной валюте.
 *
 * @param accountId идентификатор счёта
 * @param currency код валюты остатка
 * @param balance остаток в указанной валюте
 */
public record CashDto(
    UUID accountId,
    String currency,
    BigDecimal balance
) {
}
