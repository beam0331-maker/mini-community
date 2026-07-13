package com.community.communitywas.security.jwt;

import com.community.communitywas.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/**
 * 개발 가이드 v9.0 9.1 - Access Token(기본 1시간)/Refresh Token(기본 2주)을 발급/검증한다.
 * 서명 키(JWT Secret)는 application.yml을 통해 환경변수(k8s Secret)로 주입받으며 코드에 하드코딩하지 않는다(0장#5).
 */
@Component
public class JwtTokenProvider {

    private static final String CLAIM_TYPE = "type";
    private static final String TYPE_ACCESS = "access";
    private static final String TYPE_REFRESH = "refresh";

    private final SecretKey key;
    private final JwtProperties jwtProperties;

    public JwtTokenProvider(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
        this.key = Keys.hmacShaKeyFor(jwtProperties.secret().getBytes(StandardCharsets.UTF_8));
    }

    public String generateAccessToken(Long userId) {
        return generateToken(userId, TYPE_ACCESS, jwtProperties.accessTokenValiditySeconds());
    }

    public String generateRefreshToken(Long userId) {
        return generateToken(userId, TYPE_REFRESH, jwtProperties.refreshTokenValiditySeconds());
    }

    public long accessTokenValiditySeconds() {
        return jwtProperties.accessTokenValiditySeconds();
    }

    public long refreshTokenValiditySeconds() {
        return jwtProperties.refreshTokenValiditySeconds();
    }

    private String generateToken(Long userId, String type, long validitySeconds) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim(CLAIM_TYPE, type)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(validitySeconds)))
                .signWith(key)
                .compact();
    }

    /**
     * @throws JwtException 토큰이 없거나(malformed), 서명이 유효하지 않거나, 만료된 경우
     */
    public Long parseAccessTokenUserId(String token) {
        return parseUserId(token, TYPE_ACCESS);
    }

    public Long parseRefreshTokenUserId(String token) {
        return parseUserId(token, TYPE_REFRESH);
    }

    private Long parseUserId(String token, String expectedType) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        String type = claims.get(CLAIM_TYPE, String.class);
        if (!expectedType.equals(type)) {
            throw new JwtException("Unexpected token type: " + type);
        }
        return Long.valueOf(claims.getSubject());
    }
}
