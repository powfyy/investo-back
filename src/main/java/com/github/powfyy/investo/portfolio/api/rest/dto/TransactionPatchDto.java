package com.github.powfyy.investo.portfolio.api.rest.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Getter;
import org.openapitools.jackson.nullable.JsonNullable;

/**
 * Исправление операции без смены счёта и типа. Пропущенные поля сохраняют значения.
 * При изменении цены или количества сервер заново вычисляет сумму сделки.
 * При пропуске комиссии сохраняется исходная ставка или фиксированная сумма.
 * Для BUY и SELL явный {@code null} применяет текущий тариф счёта. Без тарифа или для других
 * операций он обнуляет комиссию. Число, включая ноль, фиксирует сумму. Для налога {@code null} означает ноль.
 */
@Getter
public class TransactionPatchDto {

    /**
     * Код валюты операции.
     */
    @NotBlank @Size(min = 3, max = 3)
    private JsonNullable<String> currency = JsonNullable.undefined();

    /**
     * Идентификатор инструмента в локальном справочнике.
     */
    @Positive
    private JsonNullable<Long> instrumentId = JsonNullable.undefined();

    /**
     * Количество бумаг в штуках.
     */
    @Positive @Digits(integer = 16, fraction = 8)
    private JsonNullable<BigDecimal> quantity = JsonNullable.undefined();

    /**
     * Цена одной бумаги в валюте операции.
     */
    @Positive @Digits(integer = 14, fraction = 10)
    private JsonNullable<BigDecimal> price = JsonNullable.undefined();

    /**
     * Сумма до вычета комиссии и налога, без знака направления.
     */
    @Positive @Digits(integer = 16, fraction = 8)
    private JsonNullable<BigDecimal> amount = JsonNullable.undefined();

    /**
     * Фактическая комиссия за всю операцию в валюте операции.
     */
    @PositiveOrZero @Digits(integer = 16, fraction = 8)
    private JsonNullable<BigDecimal> commission = JsonNullable.undefined();

    /**
     * Налог в валюте операции.
     */
    @PositiveOrZero @Digits(integer = 16, fraction = 8)
    private JsonNullable<BigDecimal> tax = JsonNullable.undefined();

    /**
     * Момент операции, определяющий её место в журнале.
     */
    @NotNull @PastOrPresent
    private JsonNullable<Instant> transactionDate = JsonNullable.undefined();

    /**
     * Комментарий к операции.
     */
    private JsonNullable<String> description = JsonNullable.undefined();

    public void setCurrency(String value) {
        currency = JsonNullable.of(value);
    }

    public void setInstrumentId(Long value) {
        instrumentId = JsonNullable.of(value);
    }

    public void setQuantity(BigDecimal value) {
        quantity = JsonNullable.of(value);
    }

    public void setPrice(BigDecimal value) {
        price = JsonNullable.of(value);
    }

    public void setAmount(BigDecimal value) {
        amount = JsonNullable.of(value);
    }

    public void setCommission(BigDecimal value) {
        commission = JsonNullable.of(value);
    }

    public void setTax(BigDecimal value) {
        tax = JsonNullable.of(value);
    }

    public void setTransactionDate(Instant value) {
        transactionDate = JsonNullable.of(value);
    }

    public void setDescription(String value) {
        description = JsonNullable.of(value);
    }
}
