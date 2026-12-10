package com.shopkart.repository;

import com.shopkart.entity.AccountToken;
import com.shopkart.enums.AccountTokenType;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AccountTokenRepository
        extends JpaRepository<AccountToken, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT t FROM AccountToken t
        WHERE t.tokenHash = :hash
        AND t.tokenType = :type
    """)
    Optional<AccountToken> findForUpdate(
        @Param("hash") String hash,
        @Param("type") AccountTokenType type
    );

    @Modifying
    @Query("""
        UPDATE AccountToken t
        SET t.used = true
        WHERE t.user.id = :userId
        AND t.tokenType = :type
        AND t.used = false
    """)
    int invalidateTokens(
        @Param("userId") Long userId,
        @Param("type") AccountTokenType type
    );
}