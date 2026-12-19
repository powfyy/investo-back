package com.github.powfyy.investo.auth.api.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordDto(@NotBlank @Size(min = 12, max = 256) String currentPassword,
                                @NotBlank @Size(min = 12, max = 256) String newPassword) {
    @Override
    public String toString() {
        return "ChangePasswordDto[redacted]";
    }
}
