package com.github.powfyy.investo.common.api;

import jakarta.persistence.AttributeConverter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@SuppressWarnings("ClassTypeParameterName")
public abstract class AbstractEnumConverter<E extends Enum<E> & BaseEnum<ID>, ID> implements AttributeConverter<E, ID> {

    private final Class<E> enumClass;

    @Override
    public ID convertToDatabaseColumn(E status) {
        if (status == null) {
            return null;
        }
        return status.getId();
    }

    @Override
    public E convertToEntityAttribute(ID id) {
        if (id == null) {
            return null;
        }
        return BaseEnum.getById(id, enumClass);
    }
}
