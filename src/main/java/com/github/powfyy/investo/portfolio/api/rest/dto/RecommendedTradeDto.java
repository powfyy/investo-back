package com.github.powfyy.investo.portfolio.api.rest.dto;

import com.github.powfyy.investo.rebalancing.api.dto.TradeDto;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.UUID;

/** Цена за единицу и сумма сделки в валюте торгов выбранного листинга. */
public record RecommendedTradeDto(
    UUID accountId,
    long instrumentId,
    long listingId,
    TradeDto.Direction direction,
    BigInteger lots,
    BigDecimal lotSize,
    BigDecimal price,
    BigDecimal amount,
    String currency
) {
}
