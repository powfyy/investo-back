package com.github.powfyy.investo.portfolio.internal.instrument.entity.enumeration;

import com.github.powfyy.investo.common.api.BaseEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum DividendStatus implements BaseEnum<Integer> {
    FORECAST(1, "Прогноз"),
    RECOMMENDED(2, "Рекомендовано"),
    APPROVED(3, "Утверждено"),
    PAID(4, "Выплачено"),
    CANCELLED(5, "Отменено");

    private final Integer id;
    private final String description;
}
