package com.campus.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

@Component
public class JwtUtil {

    @Value("${campus.jwt.secret}")
    private String secret;

    @Value("${campus.jwt.expire-hours:8}")
    private long expireHours;

    @Value("${campus.jwt.expire-minutes:30}")
    private long expireMinutes;

    @Value("${campus.jwt.refresh-days:7}")
    private long refreshDays;

    private SecretKey key() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String createToken(Long userId, String username, String realName,
                              List<String> roles, List<String> perms) {
        Date now = new Date();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .claim("realName", realName)
                .claim("roles", String.join(",", roles))
                .claim("perms", String.join(",", perms))
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expireHours * 3600_000L))
                .signWith(key())
                .compact();
    }

    public String createAccessToken(Long userId, String username, String realName,
                                    List<String> roles, List<String> perms, int tokenVersion) {
        Date now = new Date();
        return Jwts.builder()
                .id(java.util.UUID.randomUUID().toString())
                .subject(String.valueOf(userId))
                .claim("type", "access")
                .claim("tv", tokenVersion)
                .claim("username", username)
                .claim("realName", realName)
                .claim("roles", String.join(",", roles))
                .claim("perms", String.join(",", perms))
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expireMinutes * 60_000L))
                .signWith(key())
                .compact();
    }

    public String createRefreshToken(Long userId, int tokenVersion) {
        Date now = new Date();
        return Jwts.builder()
                .id(java.util.UUID.randomUUID().toString())
                .subject(String.valueOf(userId))
                .claim("type", "refresh")
                .claim("tv", tokenVersion)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + refreshDays * 24 * 3600_000L))
                .signWith(key())
                .compact();
    }

    public Claims parseAccess(String token) {
        Claims claims = parse(token);
        requireType(claims, "access");
        return claims;
    }

    public Claims parseRefresh(String token) {
        Claims claims = parse(token);
        requireType(claims, "refresh");
        return claims;
    }

    private void requireType(Claims claims, String expected) {
        String type = claims.get("type", String.class);
        if (!expected.equals(type)) {
            throw new io.jsonwebtoken.JwtException("token 类型不匹配");
        }
    }

    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
