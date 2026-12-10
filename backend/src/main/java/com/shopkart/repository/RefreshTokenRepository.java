package com.shopkart.repository;

import com.shopkart.entity.RefreshToken;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RefreshTokenRepository
        extends JpaRepository<RefreshToken, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT t FROM RefreshToken t
        WHERE t.tokenHash = :hash
    """)
    Optional<RefreshToken> findForUpdate(
        @Param("hash") String hash
    );

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("""
        UPDATE RefreshToken t
        SET t.revoked = true
        WHERE t.user.id = :userId
        AND t.revoked = false
    """)
    int revokeAllByUserId(
        @Param("userId") Long userId
    );

    @Modifying
    @Query("""
        UPDATE RefreshToken t
        SET t.revoked = true
        WHERE t.familyId = :familyId
        AND t.revoked = false
    """)
    int revokeFamily(
        @Param("familyId") String familyId
    );
}