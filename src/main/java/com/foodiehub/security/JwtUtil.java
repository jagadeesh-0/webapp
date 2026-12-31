package com.foodiehub.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.Date;
import javax.annotation.PostConstruct;

@Component
public class JwtUtil {
    @Value("${foodiehub.jwt.secret}") private String secret;
    @Value("${foodiehub.jwt.expiration-ms:86400000}") private long expirationMs;

    @PostConstruct public void validateSecret() {
        if (secret == null || secret.length() < 32) throw new IllegalStateException("JWT_SECRET must contain at least 32 characters.");
    }

    public String generate(String email, String role) {
        Date now = new Date();
        return Jwts.builder().setSubject(email).claim("role", role).setIssuedAt(now)
            .setExpiration(new Date(now.getTime() + expirationMs))
            .signWith(SignatureAlgorithm.HS256, secret).compact();
    }
    public String email(String token) { return claims(token).getSubject(); }
    public boolean valid(String token) {
        try { return claims(token).getExpiration().after(new Date()); }
        catch (Exception ex) { return false; }
    }
    private Claims claims(String token) { return Jwts.parser().setSigningKey(secret).parseClaimsJws(token).getBody(); }
}