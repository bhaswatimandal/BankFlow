
package com.bankflow.auth.service;

import com.bankflow.auth.dto.RefreshTokenRotation;
import com.bankflow.auth.entity.AuthUser;
import com.bankflow.auth.entity.RefreshToken;
import com.bankflow.auth.exception.InvalidRefreshTokenException;
import com.bankflow.auth.repository.RefreshTokenRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private static final int TOKEN_BYTE_LENGTH = 32;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final RefreshTokenRepository refreshTokenRepository;
    private final long expirationMs;

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            @Value("${bankflow.refresh-token.expiration-ms}")
            long expirationMs
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.expirationMs = expirationMs;
    }

    /**
     * Creates a new refresh-token session.
     */
    @Transactional
    public String createRefreshToken(AuthUser user) {

        String rawToken = generateSecureToken();

        RefreshToken refreshToken = new RefreshToken(
                user,
                hashToken(rawToken),
                UUID.randomUUID(),
                Instant.now().plusMillis(expirationMs)
        );

        refreshTokenRepository.save(refreshToken);

        return rawToken;
    }

    /**
     * Validates and rotates an existing refresh token.
     */
    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public RefreshTokenRotation rotateRefreshToken(String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            throw new InvalidRefreshTokenException(
                    "Refresh token is missing"
            );
        }

        String tokenHash = hashToken(rawToken);

        RefreshToken existingToken = refreshTokenRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new InvalidRefreshTokenException(
                        "Invalid refresh token"
                ));
       

        if (existingToken.isRevoked()) {

            revokeTokenFamily(existingToken.getFamilyId());

            throw new InvalidRefreshTokenException(
                    "Refresh token reuse detected"
            );
        }

        if (existingToken.isExpired()) {

            existingToken.revoke();
            refreshTokenRepository.save(existingToken);

            throw new InvalidRefreshTokenException(
                    "Refresh token has expired"
            );
        }
        AuthUser user = existingToken.getUser();
        existingToken.revoke();
        refreshTokenRepository.save(existingToken);

        String newRawToken = generateSecureToken();

        RefreshToken newToken = new RefreshToken(
                existingToken.getUser(),
                hashToken(newRawToken),
                existingToken.getFamilyId(),
                Instant.now().plusMillis(expirationMs)
        );

        refreshTokenRepository.save(newToken);

        return new RefreshTokenRotation(user, newRawToken);
    }

    /**
     * Revokes every token belonging to a session family.
     */
    @Transactional
    public void revokeTokenFamily(UUID familyId) {

        List<RefreshToken> familyTokens =
                refreshTokenRepository.findAllByFamilyId(familyId);

        familyTokens.forEach(RefreshToken::revoke);

        refreshTokenRepository.saveAll(familyTokens);
    }
    /**
     * Revokes the complete session associated with a refresh token.
     */
    @Transactional
    public void revokeSession(String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            return;
        }

        String tokenHash = hashToken(rawToken);

        refreshTokenRepository.findByTokenHashForUpdate(tokenHash)
                .ifPresent(refreshToken ->
                        revokeTokenFamily(refreshToken.getFamilyId())
                );
    }
    /**
     * Generates a cryptographically random token.
     */
    private String generateSecureToken() {

        byte[] tokenBytes = new byte[TOKEN_BYTE_LENGTH];

        SECURE_RANDOM.nextBytes(tokenBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(tokenBytes);
    }

    /**
     * Stores only the SHA-256 hash of the token.
     */
    private String hashToken(String rawToken) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    rawToken.getBytes(
                            java.nio.charset.StandardCharsets.UTF_8
                    )
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(
                    "SHA-256 algorithm is unavailable",
                    exception
            );
        }
    }
}
