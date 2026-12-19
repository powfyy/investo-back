package com.github.powfyy.investo.auth.api.rest.dto;

/**
 * Пара токенов, которую клиент получает при регистрации, входе или обновлении.
 *
 * @param accessToken подписанный JWT для доступа к API
 * @param refreshToken одноразовый токен для получения следующей пары
 */
public record TokensDto(String accessToken, String refreshToken) {
}
