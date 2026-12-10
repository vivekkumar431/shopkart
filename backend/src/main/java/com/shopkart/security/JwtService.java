package com.shopkart.security;

import com.shopkart.entity.User;
import com.shopkart.repository.UserRepository;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey key;
    private final long expiration;
    private final UserRepository userRepository;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration}") long expiration,
            UserRepository userRepository) {

        this.key = Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(secret));

        this.expiration = expiration;

        this.userRepository = userRepository;
    }

    public String generateToken(UserDetails userDetails) {

        User user = userRepository
                .findByEmail(userDetails.getUsername())
                .orElseThrow();

        return Jwts.builder()

                .subject(user.getEmail())

                .issuer("shopkart")

                .claim(
                        "version",
                        user.getTokenVersion())

                .issuedAt(new Date())

                .expiration(
                        new Date(
                                System.currentTimeMillis() + expiration))

                .signWith(key, Jwts.SIG.HS256)

                .compact();
    }

    public Claims extractClaims(String token) {

        return Jwts.parser()
                .verifyWith(key)
                .requireIssuer("shopkart")
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extractUsername(String token) {

        return extractClaims(token).getSubject();
    }

    public boolean isTokenValid(
            String token,
            UserDetails userDetails) {

        Claims claims = extractClaims(token);

        Number version = claims.get(
                "version",
                Number.class);

        if (version == null) {
            return false;
        }

        User user = userRepository
                .findByEmail(userDetails.getUsername())
                .orElse(null);

        return user != null

                && user.isEnabled()

                && user.isEmailVerified()

                && userDetails.isEnabled()

                && claims.getSubject()
                        .equals(userDetails.getUsername())

                && claims.getExpiration().after(new Date())

                && version.longValue() == user.getTokenVersion();
    }
}