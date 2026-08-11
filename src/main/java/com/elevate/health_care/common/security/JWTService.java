package com.elevate.health_care.common.security;

import com.elevate.health_care.auth.entity.AppUser;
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

    private static final String TOKEN_TYPE_ACCESS = "access";
    private static final String TOKEN_TYPE_REFRESH = "refresh";

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${jwt.token.expiry.time}")
    private String jwtExpireToken;

    @Value("${jwt.refresh.token.expiry.time}")
    private String jwtExpireRefreshToken;

    public String generateRefreshToken(String uid) {
        var claims = new HashMap<String, Object>();
        claims.put("id", uid);
        claims.put("type", TOKEN_TYPE_REFRESH);
        return buildToken(claims, Long.parseLong(jwtExpireRefreshToken));
    }

    public String generateToken(AppUser user) {

        var claims = new HashMap<String, Object>();
        claims.put("id", user.getId());
        claims.put("name", user.getUsername());
        claims.put("email", user.getEmail());
        claims.put("roles", user.getRoles());
        claims.put("type", TOKEN_TYPE_ACCESS);

        return buildToken(claims, Long.parseLong(jwtExpireToken));

    }

    private String buildToken(HashMap<String, Object> claims, Long timeToExpire) {
        return Jwts.builder().claims(claims).issuedAt(new Date(System.currentTimeMillis())).expiration(Date.from(Instant.now().plusMillis(timeToExpire))).signWith(getSecretKey()).compact();

    }

    private <T> T extractClaim(String token, Function<Claims, T> resolver) {
        Claims claims = Jwts.parser().verifyWith(getSecretKey()).build().parseSignedClaims(token).getPayload();
        return resolver.apply(claims);
    }

    /**
     * Returns the {@code id} claim embedded in a token (the subject user's UUID
     * as a string). Used by the refresh flow to reload the user before validating.
     */
    public String extractUserId(String token) {
        return extractClaim(token, claims -> claims.get("id", String.class));
    }

    public String extractEmail(String token) {
        return extractClaim(token, claims -> claims.get("email", String.class));
    }

    /**
     * True only for tokens issued as refresh tokens ({@code type == "refresh"}).
     * Guards the refresh rotation flow against access tokens being replayed there.
     */
    public boolean isRefreshToken(String token) {
        return TOKEN_TYPE_REFRESH.equals(extractClaim(token, claims -> claims.get("type", String.class)));
    }

    public long accessTokenExpiryMillis() {
        return Long.parseLong(jwtExpireToken);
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
