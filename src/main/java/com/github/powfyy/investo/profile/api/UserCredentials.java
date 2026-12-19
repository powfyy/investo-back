package com.github.powfyy.investo.profile.api;

import java.util.UUID;

/**
 * Данные учётной записи для проверки входа.
 *
 * @param id идентификатор пользователя
 * @param passwordHash хеш пароля
 * @param active разрешён ли вход в учётную запись
 */
public record UserCredentials(UUID id, String passwordHash, boolean active) {

    /** Исключает хеш пароля из строкового представления. */
    @Override
    public String toString() {
        return "UserCredentials[id=" + id + ", active=" + active + "]";
    }
}
