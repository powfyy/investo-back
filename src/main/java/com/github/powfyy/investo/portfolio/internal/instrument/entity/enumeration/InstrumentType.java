package com.github.powfyy.investo.portfolio.internal.instrument.entity.enumeration;

import com.github.powfyy.investo.common.api.BaseEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum InstrumentType implements BaseEnum<Integer> {
    STOCK(1, "Акция"),
    BOND(2, "Облигация"),
    FUND(3, "Фонд");

    private final Integer id;
    private final String description;
}
