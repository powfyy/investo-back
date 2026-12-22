package com.github.powfyy.investo.rebalancing.api;

/**
 * Поиск прерван до доказательства оптимальности.
 */
public class SearchLimitExceededException extends RuntimeException {

    public SearchLimitExceededException() {
        super("Превышен лимит точного поиска. Оптимальность не доказана.");
    }
}
