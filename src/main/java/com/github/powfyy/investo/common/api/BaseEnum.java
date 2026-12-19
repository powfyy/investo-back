package com.github.powfyy.investo.common.api;


import java.util.Objects;
import java.util.stream.Stream;

/**
 * Интерфейс, реализуемый классами перечислений, предоставляющими уникальный идентификатор и метод для получения объекта по нему.
 *
 * @param <IdT> тип идентификатора
 */
public interface BaseEnum<IdT> {


    /**
     * Метод, возвращающий объект перечисления по его уникальному идентификатору.
     */
    static <EnumT extends Enum<EnumT> & BaseEnum<IdT>, IdT> EnumT getById(IdT id, Class<EnumT> clazz) {
        return Stream.of(clazz.getEnumConstants())
            .filter(value -> Objects.equals(value.getId(), id))
            .findFirst()
            .orElseThrow(
                () -> new IllegalStateException(String.format("Не удалось найти %s по id[%s]", clazz.getSimpleName(), id)));
    }

    IdT getId();

    String getDescription();
}
