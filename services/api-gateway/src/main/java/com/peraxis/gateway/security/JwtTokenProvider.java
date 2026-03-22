package com.peraxis.gateway.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.function.Function;

/**
 * Stateless JWT validator for the API Gateway.
 * The gateway never ISSUES tokens — it only validates them and forwards claims downstream.
 */
@Slf4j
@Component
public class JwtTokenProvider {

    @Value("${jwt.secret}") private String jwtSecret;

    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parser().verifyWith(signingKey()).build().parseSignedClaims(token);
            return true;
        } catch (ExpiredJwtException e) {
            log.debug("JWT expired: {}", e.getMessage());
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("JWT invalid: {}", e.getMessage());
        }
        return false;
    }

    public String extractUserId(String token) {
        return extract(token, Claims::getSubject);
    }

    public String extractEmail(String token) {
        return extract(token, c -> c.get("email", String.class));
    }

    public String extractRole(String token) {
        return extract(token, c -> c.get("role", String.class));
    }

    public boolean isExpired(String token) {
        try {
            extract(token, Claims::getExpiration);
            return false;
        } catch (ExpiredJwtException e) {
            return true;
        }
    }

    private <T> T extract(String token, Function<Claims, T> resolver) {
        return resolver.apply(
            Jwts.parser().verifyWith(signingKey()).build()
                .parseSignedClaims(token).getPayload()
        );
    }
}
