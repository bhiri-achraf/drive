package com.drive.drive.auth;

import com.drive.drive.common.exception.NotFoundException;
import com.drive.drive.common.exception.UnauthorizedException;
import com.drive.drive.user.UserEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class RefreshTokenService {

    // what renew() gives back: the user, and their new refresh token
    public record Renewed(UserEntity user, String refreshToken) {
    }

    private final RefreshTokenRepository refreshTokenRepository;
    private final Duration lifetime;
    private final SecureRandom random = new SecureRandom();

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository,
                               @Value("${app.refresh-token-days}") long days) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.lifetime = Duration.ofDays(days);
    }

    // login: one row = one logged-in device
    @Transactional
    public String open(UserEntity user, String userAgent, String ip) {
        String token = newToken();
        RefreshTokenEntity row = new RefreshTokenEntity();
        row.setUser(user);
        row.setTokenHash(hash(token)); // only the hash is saved, the raw token goes to the user
        row.setUserAgent(shorten(userAgent));
        row.setIp(ip);
        row.setExpiresAt(Instant.now().plus(lifetime));
        refreshTokenRepository.save(row);
        return token;
    }

    // refresh: the old token stops working, a new one replaces it
    @Transactional
    public Renewed renew(String token) {
        RefreshTokenEntity row = refreshTokenRepository.findAndLockByHash(hash(token))
                .filter(t -> t.getRevokedAt() == null)
                .filter(t -> t.getExpiresAt().isAfter(Instant.now()))
                .filter(t -> t.getUser().isActive())
                .orElseThrow(() -> new UnauthorizedException("Please log in again"));
        String newToken = newToken();
        row.setTokenHash(hash(newToken)); // replacing the hash is what kills the old token
        row.setExpiresAt(Instant.now().plus(lifetime));
        return new Renewed(row.getUser(), newToken);
    }

    // logout
    @Transactional
    public void close(String token) {
        refreshTokenRepository.findAndLockByHash(hash(token)).ifPresent(this::revoke);
    }

    // "my devices"
    public List<SessionResponse> findActive(Long userId) {
        return refreshTokenRepository
                .findByUserIdAndRevokedAtIsNullAndExpiresAtAfterOrderByIdDesc(userId, Instant.now())
                .stream().map(SessionResponse::from).toList();
    }

    // log out one device; someone else's id gives 404, so nobody learns it exists
    @Transactional
    public void closeOne(Long userId, Long id) {
        revoke(refreshTokenRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Session not found: " + id)));
    }

    private void revoke(RefreshTokenEntity row) {
        if (row.getRevokedAt() == null) {
            row.setRevokedAt(Instant.now());
        }
    }

    private String newToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    // SHA-256 is enough here: the token is long and random, nobody can guess it
    private String hash(String token) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private String shorten(String userAgent) {
        return userAgent == null || userAgent.length() <= 500 ? userAgent : userAgent.substring(0, 500);
    }
}
