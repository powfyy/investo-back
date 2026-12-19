package com.github.powfyy.investo.profile.api.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import org.openapitools.jackson.nullable.JsonNullable;

@Getter
public class UserPatchDto {

    @Size(max = 100)
    private JsonNullable<String> firstName = JsonNullable.undefined();

    @Size(max = 100)
    private JsonNullable<String> lastName = JsonNullable.undefined();

    @NotBlank
    @Size(max = 3)
    private JsonNullable<String> defaultCurrency = JsonNullable.undefined();

    @NotBlank
    @Size(max = 50)
    private JsonNullable<String> timezone = JsonNullable.undefined();

    // Jackson 3 вызывает сеттер только для переданного поля, включая явный null.
    public void setFirstName(String value) {
        firstName = JsonNullable.of(value);
    }

    public void setLastName(String value) {
        lastName = JsonNullable.of(value);
    }

    public void setDefaultCurrency(String value) {
        defaultCurrency = JsonNullable.of(value);
    }

    public void setTimezone(String value) {
        timezone = JsonNullable.of(value);
    }
}
