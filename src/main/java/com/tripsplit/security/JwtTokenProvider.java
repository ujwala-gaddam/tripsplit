package com.tripsplit.security;

import com.tripsplit.exception.UnauthorizedException;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SecurityException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.List;

/**
 * Thread-safe provider for creating, validating, and parsing JWT tokens.
 * <p>
 * Supports two token types:
 * <ul>
 *   <li><strong>Access token</strong> — short-lived (default 24h), carries user ID,
 *       username, email, and roles in custom claims.</li>
 *   <li><strong>Refresh token</strong> — long-lived (default 7d), carries only the
 *       user ID and a type claim to prevent reuse as an access token.</li>
 * </ul>
 */
@Slf4j
@Component
public class JwtTokenProvider {

    private static final String CLAIM_USER_ID = "userId";
    private static final String CLAIM_EMAIL = "email";
    private static final String CLAIM_ROLES = "roles";
    private static final String CLAIM_TOKEN_TYPE = "type";
    private static final String TOKEN_TYPE_ACCESS = "access";
    private static final String TOKEN_TYPE_REFRESH = "refresh";

    private final SecretKey signingKey;
    private final long accessTokenExpirationMs;
    private final long refreshTokenExpirationMs;

    public JwtTokenProvider(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms}") long accessTokenExpirationMs,
            @Value("${app.jwt.refresh-expiration-ms}") long refreshTokenExpirationMs) {
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        this.accessTokenExpirationMs = accessTokenExpirationMs;
        this.refreshTokenExpirationMs = refreshTokenExpirationMs;
    }

    /**
     * Generates an access token for the given user principal.
     *
     * @param principal the authenticated user
     * @return signed JWT access token string
     */
    public String generateAccessToken(UserPrincipal principal) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + accessTokenExpirationMs);

        List<String> roles = principal.getAuthorities().stream()
                .map(auth -> auth.getAuthority().replace("ROLE_", ""))
                .toList();

        return Jwts.builder()
                .subject(principal.getUsername())
                .claim(CLAIM_USER_ID, principal.getId())
                .claim(CLAIM_EMAIL, principal.getEmail())
                .claim(CLAIM_ROLES, roles)
                .claim(CLAIM_TOKEN_TYPE, TOKEN_TYPE_ACCESS)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey)
                .compact();
    }

    /**
     * Generates a refresh token for the given user ID.
     *
     * @param userId the user ID
     * @return signed JWT refresh token string
     */
    public String generateRefreshToken(Long userId) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + refreshTokenExpirationMs);

        return Jwts.builder()
                .subject(userId.toString())
                .claim(CLAIM_TOKEN_TYPE, TOKEN_TYPE_REFRESH)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey)
                .compact();
    }

    /**
     * Validates the given token and returns the parsed claims.
     *
     * @param token the JWT token string
     * @return parsed claims if the token is valid
     * @throws UnauthorizedException if the token is invalid, expired, or malformed
     */
    public Claims validateAndParseToken(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (ExpiredJwtException e) {
            log.warn("JWT token expired: {}", e.getMessage());
            throw new UnauthorizedException("JWT token has expired. Please authenticate again.");
        } catch (SecurityException e) {
            log.warn("JWT signature validation failed: {}", e.getMessage());
            throw new UnauthorizedException("Invalid JWT signature.");
        } catch (MalformedJwtException e) {
            log.warn("Malformed JWT token: {}", e.getMessage());
            throw new UnauthorizedException("Malformed JWT token.");
        } catch (IllegalArgumentException e) {
            log.warn("JWT token is empty or null: {}", e.getMessage());
            throw new UnauthorizedException("JWT token is missing.");
        } catch (UnsupportedJwtException e) {
            log.warn("Unsupported JWT token: {}", e.getMessage());
            throw new UnauthorizedException("Unsupported JWT token format.");
        }
    }

    /**
     * Validates a refresh token and extracts the user ID.
     *
     * @param token the refresh token
     * @return the user ID embedded in the token
     */
    public Long validateAndGetUserIdFromRefreshToken(String token) {
        Claims claims = validateAndParseToken(token);
        String tokenType = claims.get(CLAIM_TOKEN_TYPE, String.class);

        if (!TOKEN_TYPE_REFRESH.equals(tokenType)) {
            throw new UnauthorizedException("Invalid token type. Expected refresh token.");
        }

        return Long.valueOf(claims.getSubject());
    }

    /**
     * Extracts the username (subject) from the token without full validation.
     * Intended only for pre-authentication; validation is done by the filter.
     */
    public String getUsernameFromToken(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    /**
     * Extracts the user ID from the custom claim.
     */
    public Long getUserIdFromToken(String token) {
        Claims claims = validateAndParseToken(token);
        return claims.get(CLAIM_USER_ID, Long.class);
    }

    /**
     * Extracts the email from the custom claim.
     */
    public String getEmailFromToken(String token) {
        Claims claims = validateAndParseToken(token);
        return claims.get(CLAIM_EMAIL, String.class);
    }

    /**
     * Extracts the roles from the custom claim.
     */
    @SuppressWarnings("unchecked")
    public List<String> getRolesFromToken(String token) {
        Claims claims = validateAndParseToken(token);
        return claims.get(CLAIM_ROLES, List.class);
    }

    /**
     * Returns the access token expiration duration in milliseconds.
     */
    public long getAccessTokenExpirationMs() {
        return accessTokenExpirationMs;
    }
}
