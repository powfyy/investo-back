package com.github.powfyy.investo.auth.internal.repository;

import com.github.powfyy.investo.auth.internal.entity.RefreshTokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshTokenEntity, byte[]> {

    @Modifying
    @Query("delete from RefreshTokenEntity t where t.userId = :userId and t.expiresAt <= CURRENT_TIMESTAMP")
    void deleteExpired(UUID userId);

    @Modifying
    @NativeQuery("""
        insert into refresh_tokens (user_id, token_hash, expires_at)
        values (:userId, :tokenHash, now() + :ttlMillis * interval '1 millisecond')
        """)
    void insert(UUID userId, byte[] tokenHash, long ttlMillis);

    // DELETE RETURNING позволяет только одному из параллельных запросов получить user_id.
    @NativeQuery("""
        with consumed as (
            delete from refresh_tokens
            where token_hash = :tokenHash and expires_at > now()
            returning user_id
        )
        select user_id from consumed
        """)
    Optional<UUID> consume(byte[] tokenHash);

    @Modifying
    @Query("delete from RefreshTokenEntity t where t.tokenHash = :tokenHash")
    void revoke(byte[] tokenHash);
}
