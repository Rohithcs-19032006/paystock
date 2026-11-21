package com.paystock.order.controller;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import io.jsonwebtoken.SignatureAlgorithm;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * Issues short-lived JWTs for local development and manual testing.
 * Only active under the "dev" Spring profile — never deployed to production.
 */
@RestController
@RequestMapping("/dev/token")
@Profile("dev")
public class DevTokenController {

    private final SecretKey signingKey;
    private final String issuer;

    public DevTokenController(
            @Value("${security.jwt.signing-key}") String signingKey,
            @Value("${security.jwt.issuer:paystock}") String issuer) {
        this.signingKey = Keys.hmacShaKeyFor(signingKey.getBytes(StandardCharsets.UTF_8));
        this.issuer = issuer;
    }

    /**
     * GET /dev/token?subject=alice&role=CUSTOMER  → JWT for a customer
     * GET /dev/token?subject=admin&role=ADMIN     → JWT for an admin
     */
    @GetMapping
    public Map<String, String> token(
            @RequestParam(defaultValue = "test-user") String subject,
            @RequestParam(defaultValue = "CUSTOMER") String role) {
        Instant now = Instant.now();
        String token = Jwts.builder()
                .subject(subject)
                .issuer(issuer)
                .claim("roles", List.of(role))
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(3600)))


                .signWith(signingKey, SignatureAlgorithm.HS256)

                .compact();
        return Map.of("token", token, "subject", subject, "role", role);
    }
}
