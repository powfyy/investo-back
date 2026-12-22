package com.github.powfyy.investo.rebalancing.api.dto;

import java.math.BigInteger;

/**
 * План сделки в целых лотах выбранного режима торгов.
 */
public record TradeDto(BudgetDto budget, long instrumentId, long listingId, Direction direction, BigInteger lots) {

    public enum Direction {BUY, SELL}
}
