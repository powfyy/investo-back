package com.github.powfyy.investo.portfolio.internal.entity.enumeration.converter;

import com.github.powfyy.investo.common.api.AbstractEnumConverter;
import com.github.powfyy.investo.portfolio.internal.entity.enumeration.TransactionType;
import jakarta.persistence.Converter;

@Converter
public class TransactionTypeConverter extends AbstractEnumConverter<TransactionType, Integer> {

    public TransactionTypeConverter() {
        super(TransactionType.class);
    }
}
