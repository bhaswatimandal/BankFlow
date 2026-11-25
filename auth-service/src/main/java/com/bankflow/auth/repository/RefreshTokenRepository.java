
package com.bankflow.auth.repository;

import com.bankflow.auth.entity.RefreshToken;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository
        extends JpaRepository<RefreshToken, UUID> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    List<RefreshToken> findAllByFamilyId(UUID familyId);

    List<RefreshToken> findAllByUser_UserId(UUID userId);
    
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
           SELECT token
           FROM RefreshToken token
           JOIN FETCH token.user
           WHERE token.tokenHash = :tokenHash
           """)
    Optional<RefreshToken> findByTokenHashForUpdate(
            @Param("tokenHash") String tokenHash
    );
}
