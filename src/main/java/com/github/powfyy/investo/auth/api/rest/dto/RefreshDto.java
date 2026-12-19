package com.github.powfyy.investo.auth.api.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Запрос на обновление токенов или выход из системы.
 *
 * @param refreshToken токен обновления, который нужно обменять или отозвать
 */
public record RefreshDto(@NotBlank @Size(max = 4096) String refreshToken) {
}
