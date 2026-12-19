package com.github.powfyy.investo.profile.internal.repository;

import com.github.powfyy.investo.profile.internal.entity.UserEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;

import java.util.Optional;
import java.util.UUID;

/** Доступ к учётным записям внутри модуля профиля. */
public interface UserRepository extends JpaRepository<UserEntity, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    public Optional<UserEntity> findByIdAndActiveTrue(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    public Optional<UserEntity> findByEmail(String email);

    public boolean existsByIdAndActiveTrue(UUID id);

    @Modifying
    @NativeQuery("""
        insert into users (id, email, password_hash, default_currency, timezone, active, created_date, last_modified_date)
        values (:id, :email, :passwordHash, 'RUB', 'UTC', true, now(), now())
        on conflict (email) do nothing
        """)
    public int insertIfAbsent(UUID id, String email, String passwordHash);
}
