package com.xiaoxiao1688.inspectflow.auth.service;

import com.xiaoxiao1688.inspectflow.auth.model.AuthUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;

@Service
public class JwtTokenService {

    private final SecretKey secretKey;
    private final long accessTokenExpireSeconds;

    public JwtTokenService(
            @Value("${app.security.jwt-secret}") String secret,
            @Value("${app.security.access-token-expire-seconds}") long accessTokenExpireSeconds
    ) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTokenExpireSeconds = accessTokenExpireSeconds;
    }

    public String generateToken(AuthUser authUser) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(authUser.username())
                .claim("userId", authUser.userId())
                .claim("tenantId", authUser.tenantId())
                .claim("nickname", authUser.nickname())
                .claim("roles", authUser.roles())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(accessTokenExpireSeconds)))
                .signWith(secretKey)
                .compact();
    }

    public AuthUser parseToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        Object rolesClaim = claims.get("roles");
        List<String> roles = rolesClaim instanceof List<?> list
                ? list.stream().map(String::valueOf).toList()
                : List.of();

        return new AuthUser(
                claims.get("userId", Long.class),
                claims.get("tenantId", Long.class),
                claims.getSubject(),
                claims.get("nickname", String.class),
                roles
        );
    }
}
