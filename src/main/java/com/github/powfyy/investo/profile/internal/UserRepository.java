package com.github.powfyy.investo.profile.internal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;

import java.util.Optional;
import java.util.UUID;

/** Доступ к учётным записям внутри модуля профиля. */
interface UserRepository extends JpaRepository<UserEntity, UUID> {

    Optional<UserEntity> findByEmail(String email);

    boolean existsByIdAndActiveTrue(UUID id);

    @Modifying
    @NativeQuery("""
        insert into users (id, email, password_hash, default_currency, timezone, active, created_date, last_modified_date)
        values (:id, :email, :passwordHash, 'RUB', 'UTC', true, now(), now())
        on conflict (email) do nothing
        """)
    int insertIfAbsent(UUID id, String email, String passwordHash);
}
