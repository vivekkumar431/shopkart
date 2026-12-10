package com.shopkart;

import com.shopkart.util.TokenUtils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TokenUtilsTest {

    @Test
    void shouldGenerateUniqueTokens() {

        String first = TokenUtils.generateToken();

        String second = TokenUtils.generateToken();

        assertEquals(43, first.length());

        assertNotEquals(first, second);
    }

    @Test
    void shouldHashTokensConsistently() {

        String token = TokenUtils.generateToken();

        String hash = TokenUtils.hashToken(token);

        assertEquals(64, hash.length());

        assertNotEquals(token, hash);

        assertEquals(
            hash,
            TokenUtils.hashToken(token)
        );
    }
}