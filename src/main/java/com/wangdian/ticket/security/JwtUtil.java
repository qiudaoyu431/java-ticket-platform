package com.wangdian.ticket.security;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
@Component
public class JwtUtil {
    private final SecretKey key;
    private final long expireMs;
    public JwtUtil(@Value("${app.jwt.secret}") String secret, @Value("${app.jwt.expire-hours:24}") long hours) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireMs = hours * 3600_000L;
    }
    public String generate(Long userId, String username, String role) {
        Date now = new Date();
        return Jwts.builder().subject(username)
                .claim("uid", userId).claim("role", role)
                .issuedAt(now).expiration(new Date(now.getTime() + expireMs))
                .signWith(key).compact();
    }
    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
}
