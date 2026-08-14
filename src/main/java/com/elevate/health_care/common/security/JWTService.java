package com.elevate.health_care.common.security;

import com.elevate.health_care.features.auth.enitity.AppUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class JWTService {

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${jwt.token.expiry.time}")
    private String jwtExpireToken;

    @Value("${jwt.refresh.token.expiry.time}")
    private String jwtExpireRefreshToken;

    /**
     * {@code jti} is a random per-token id, not read anywhere today — it exists so two refresh
     * tokens minted for the same user never collide (the rest of the claims can be identical if
     * both are issued within the same millisecond), which matters once a token is persisted by
     * its hash (see {@code AuthServiceImpl}'s refresh-token revocation store).
     */
    public String generateRefreshToken(String uid) {
        var claims = new HashMap<String, Object>();
        claims.put("id", uid);
        claims.put("jti", java.util.UUID.randomUUID().toString());
        return buildToken(claims, Long.parseLong(jwtExpireRefreshToken));
    }

    public String generateToken(AppUser user) {

        var claims = new HashMap<String, Object>();
        claims.put("id", user.getId());
        claims.put("name", user.getUsername());
        claims.put("email", user.getEmail());
        claims.put("roles", user.getRoles());

        return buildToken(claims, Long.parseLong(jwtExpireToken));

    }

    private String buildToken(HashMap<String, Object> claims, Long timeToExpire) {
        return Jwts.builder().claims(claims).issuedAt(new Date(System.currentTimeMillis())).expiration(Date.from(Instant.now().plusMillis(timeToExpire))).signWith(getSecretKey()).compact();

    }

    private <T> T extractClaim(String token, Function<Claims, T> resolver) {
        Claims claims = Jwts.parser().verifyWith(getSecretKey()).build().parseSignedClaims(token).getPayload();
        return resolver.apply(claims);
    }

    /** Public: also used by {@code AuthServiceImpl} to resolve the user id off a refresh token. */
    public String extractUserId(String token) {
        return extractClaim(token, claims -> claims.get("id", String.class));
    }

    public String extractEmail(String token) {
        return extractClaim(token, claims -> claims.get("email", String.class));
    }

    /** The token's {@code exp} claim, for persisting alongside a stored refresh-token record. */
    public Instant extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration).toInstant();
    }

    public boolean isValid(String token, AppUser userDetails) {
        final String id = extractUserId(token);
        return id != null && id.equals(userDetails.getId().toString()) && !isExpired(token);
    }

    private boolean isExpired(String token) {
        return extractClaim(token, Claims::getExpiration).before(new Date());
    }

    private SecretKey getSecretKey() {
        byte[] keyBytes = Decoders.BASE64.decode(jwtSecret);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
