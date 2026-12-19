package com.github.powfyy.investo.portfolio.internal.entity.enumeration;

import com.github.powfyy.investo.common.api.BaseEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum TransactionType implements BaseEnum<Integer> {
    BUY(1, "Покупка"),
    SELL(2, "Продажа"),
    DEPOSIT(3, "Пополнение"),
    WITHDRAWAL(4, "Вывод средств"),
    DIVIDEND(5, "Дивиденды"),
    COUPON(6, "Купон"),
    INTEREST(7, "Проценты"),
    COMMISSION(8, "Комиссия"),
    TAX(9, "Налог"),
    REDEMPTION(10, "Погашение"),
    AMORTIZATION(11, "Амортизация"),
    TRANSFER_IN(12, "Входящий перевод"),
    TRANSFER_OUT(13, "Исходящий перевод"),
    OPENING_BALANCE(14, "Начальный остаток");

    private final Integer id;
    private final String description;
}
