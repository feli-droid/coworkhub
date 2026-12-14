package com.coworkhub.security;

import com.coworkhub.config.ClockConfig;
import com.coworkhub.persistence.enums.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Optional;

@Service
public class JwtService {

    private static final int MIN_SECRET_BYTES = 32;   // HS256 exige 256 bits

    private final String secret;
    private final long expirationMinutes;
    private final Clock clock;
    private SecretKey key;

    public JwtService(@Value("${coworkhub.jwt.secret}") String secret,
                      @Value("${coworkhub.jwt.expiration-minutes:60}") long expirationMinutes,
                      @Qualifier(ClockConfig.UTC_CLOCK) Clock clock) {
        this.secret = secret;
        this.expirationMinutes = expirationMinutes;
        this.clock = clock;
    }

    /** Valida la configuración al arrancar. */
    @PostConstruct
    void init() {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("coworkhub.jwt.secret debe tener al menos " + MIN_SECRET_BYTES + " caracteres");
        }
        if (expirationMinutes <= 0) {
            throw new IllegalStateException("coworkhub.jwt.expiration-minutes debe ser mayor que 0");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
    }

    public String generateToken(AuthUser user) {
        Instant now = Instant.now(clock);
        return Jwts.builder()
                .subject(user.getUsername())
                .claim("cuentaId", user.getAccountId())
                .claim("rol", user.getRole().name())
                .claim("miembroId", user.getMemberId())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expirationMinutes, ChronoUnit.MINUTES)))
                .signWith(key)
                .compact();
    }

    public long getExpirationSeconds() {
        return expirationMinutes * 60;
    }

    /** Devuelve el usuario del token, o vacío si el token está alterado, vencido o mal formado. */
    public Optional<AuthUser> parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            return Optional.of(new AuthUser(
                    toLong(claims.get("cuentaId")),
                    claims.getSubject(),
                    "",
                    Role.valueOf(claims.get("rol", String.class)),
                    toLong(claims.get("miembroId"))));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private Long toLong(Object value) {
        return (value instanceof Number n) ? n.longValue() : null;
    }
}