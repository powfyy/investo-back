package com.github.powfyy.investo.portfolio.internal.instrument.entity.enumeration.converter;

import com.github.powfyy.investo.common.api.AbstractEnumConverter;
import com.github.powfyy.investo.portfolio.internal.instrument.entity.enumeration.InstrumentType;
import jakarta.persistence.Converter;

@Converter
public class InstrumentTypeConverter extends AbstractEnumConverter<InstrumentType, Integer> {

    public InstrumentTypeConverter() {
        super(InstrumentType.class);
    }
}
