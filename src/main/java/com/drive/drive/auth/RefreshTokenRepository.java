package com.drive.drive.auth;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshTokenEntity, Long> {

    // JPQL uses Java names: the class RefreshTokenEntity and its field tokenHash
    // locked, so the same refresh token can't be used twice at the same time
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from RefreshTokenEntity t where t.tokenHash = :hash")
    Optional<RefreshTokenEntity> findAndLockByHash(String hash);

    // "my devices": still valid, newest first
    List<RefreshTokenEntity> findByUserIdAndRevokedAtIsNullAndExpiresAtAfterOrderByIdDesc(Long userId, Instant now);

    Optional<RefreshTokenEntity> findByIdAndUserId(Long id, Long userId);
}
