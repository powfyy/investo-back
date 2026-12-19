package com.github.powfyy.investo.profile.api;

import java.util.Optional;
import java.util.UUID;

/** Операции модуля профиля с учётными записями. Адрес электронной почты передаётся в нижнем регистре. */
public interface UserApi {

    /** Создаёт учётную запись и возвращает её UUID. Если адрес занят, возвращает пустой результат. */
    Optional<UUID> createIfAbsent(String email, String passwordHash);

    /** Возвращает данные для проверки пароля, в том числе для отключённых учётных записей. */
    Optional<UserCredentials> findCredentials(String email);

    /** Проверяет, существует ли активная учётная запись с указанным UUID. */
    boolean isActive(UUID userId);
}
