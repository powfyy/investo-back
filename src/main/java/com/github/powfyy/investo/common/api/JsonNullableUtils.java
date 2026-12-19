package com.github.powfyy.investo.common.api;

import lombok.experimental.UtilityClass;
import org.mapstruct.Condition;
import org.openapitools.jackson.nullable.JsonNullable;

@UtilityClass
public class JsonNullableUtils {

    @Condition
    public static boolean isPresent(JsonNullable<?> value) {
        return value != null && value.isPresent();
    }

    public static <T> T unwrap(JsonNullable<T> value) {
        return value == null ? null : value.orElse(null);
    }
}
