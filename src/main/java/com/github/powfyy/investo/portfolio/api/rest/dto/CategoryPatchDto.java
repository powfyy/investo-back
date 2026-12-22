package com.github.powfyy.investo.portfolio.api.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import org.openapitools.jackson.nullable.JsonNullable;

/** Пропущенные поля сохраняются. Явный null очищает описание. */
@Getter
public class CategoryPatchDto {

    @NotBlank @Size(max = 255)
    private JsonNullable<String> name = JsonNullable.undefined();

    private JsonNullable<String> description = JsonNullable.undefined();

    public void setName(String value) {
        name = JsonNullable.of(value);
    }

    public void setDescription(String value) {
        description = JsonNullable.of(value);
    }
}
