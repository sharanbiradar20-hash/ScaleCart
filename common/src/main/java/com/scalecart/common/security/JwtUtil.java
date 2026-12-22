package com.scalecart.common.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
// JWT secret comes only from the environment (JWT_SECRET). Startup fails fast if it is missing or too short, so a weak secret can never silently run in production.

@Component
public class JwtUtil {
    private final SecretKey key;
    private final long expirationMs;
    public JwtUtil(@Value("${scalecart.jwt.secret:}") String secret, @Value("${scalecart.jwt.expiration-ms:86400000}") long expirationMs) {
        if (secret == null || secret.length()<32) throw new IllegalStateException("JWT_SECRET must be set and at least 32 characters");
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }
    public String generate(long userId, String email, String role) {
        Date now = new Date();
        return Jwts.builder().subject(email).claim("userId", userId).claim("role", role).issuedAt(now).expiration(new Date(now.getTime() + expirationMs)).signWith(key).compact();
    }
    public AuthPrincipal parse(String token) {
        Claims c = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        return new AuthPrincipal(((Number) c.get("userId")).longValue(), c.getSubject(),(String) c.get("role"));
    }
}
