package com.github.powfyy.investo.auth.api.rest.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Locale;

/**
 * Данные для регистрации и входа.
 *
 * @param email    адрес электронной почты пользователя
 * @param password пароль длиной от 12 до 256 символов
 */
public record CredentialsDto(@NotBlank @Email @Size(max = 255) String email,
                             @NotBlank @Size(min = 12, max = 256) String password) {

    /**
     * Возвращает адрес в нижнем регистре независимо от локали сервера.
     */
    public String normalizedEmail() {
        return email.toLowerCase(Locale.ROOT);
    }
}
