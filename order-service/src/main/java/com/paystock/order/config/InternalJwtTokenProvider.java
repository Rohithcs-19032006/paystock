package com.paystock.order.config;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;

@Component
public class InternalJwtTokenProvider {

    private final SecretKey signingKey;
    private final String issuer;

    public InternalJwtTokenProvider(
            @Value("${security.jwt.signing-key}") String signingKey,
            @Value("${security.jwt.issuer:paystock}") String issuer) {
        this.signingKey = Keys.hmacShaKeyFor(signingKey.getBytes(StandardCharsets.UTF_8));
        this.issuer = issuer;
    }

    public String generateServiceToken() {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject("order-service")
                .issuer(issuer)
                .claim("roles", List.of("ADMIN"))
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(300)))
                .signWith(signingKey, SignatureAlgorithm.HS256)
                .compact();
    }
}
