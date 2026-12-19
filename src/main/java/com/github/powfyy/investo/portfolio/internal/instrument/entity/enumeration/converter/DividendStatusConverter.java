package com.github.powfyy.investo.portfolio.internal.instrument.entity.enumeration.converter;

import com.github.powfyy.investo.common.api.AbstractEnumConverter;
import com.github.powfyy.investo.portfolio.internal.instrument.entity.enumeration.DividendStatus;
import jakarta.persistence.Converter;

@Converter
public class DividendStatusConverter extends AbstractEnumConverter<DividendStatus, Integer> {

    public DividendStatusConverter() {
        super(DividendStatus.class);
    }
}
