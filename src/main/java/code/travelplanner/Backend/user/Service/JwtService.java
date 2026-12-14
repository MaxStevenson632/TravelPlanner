package code.travelplanner.Backend.user.Service;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;


import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;

@Service
public class JwtService {

    @Value("${jwt.secret-key}")
    private String securityKey;

    @Value("${jwt.expiration-time}")
    private long expirationTime;

    private final Cache deniedTokensCache;

    public JwtService(CacheManager cacheManager) {
        this.deniedTokensCache = cacheManager.getCache("deniedTokens");
    }

    /* Generate token
    * Done when user logs in */
    public String generateToken (Long userId, String username) {
        return Jwts.builder()
                .id(UUID.randomUUID().toString()) // JWT Id field
                .subject(String.valueOf(userId)) // Who has logged in
                .claim("name", username) // Custom claim - name to pass along with token
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationTime))
                .signWith(getSigningKey()) // Sign with secret key
                .compact();
    }

    /* Extract userId from token
    * Called on every request requiring authentication */
    public Long extractUserId(String token) {
        String subject = extractClaims(token).getSubject();
        return Long.parseLong(subject);
    }

    public String extractTokenJti(String token) {
        String jti = (extractClaims(token).getId());
        return jti;
    }

    /* Validate token
    * Checks for expired and incorrectly signed tokens
     */
    public boolean isTokenValid(String token) {
        try {
            extractClaims(token);
            return true;

        } catch (SecurityException e) {
            System.out.println("Invalid JWT signature: " + e.getMessage());
        } catch (MalformedJwtException e) {
            System.out.println("Invalid JWT token: " + e.getMessage());
        } catch (ExpiredJwtException e) {
            System.out.println("JWT token is expired: " + e.getMessage());
        } catch (UnsupportedJwtException e) {
            System.out.println("JWT token is unsupported: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            System.out.println("JWT claims string is empty: " + e.getMessage());
        }
        return false;
    }

    public void denyToken(String token) {

        Claims claims = extractClaims(token);
        Duration ttl = Duration.between(Instant.now(), claims.getExpiration().toInstant());
        if (ttl.isNegative() || ttl.isZero()) {
            return;
        }

        deniedTokensCache.put(claims.getId(), "1");
    }

    public boolean isDenied(String jti) {

        return deniedTokensCache.get(jti) != null;
    }

    private Claims extractClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey()) // Verify signature
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getSigningKey() {
        byte[] KeyBytes = Decoders.BASE64.decode(securityKey);
        return Keys.hmacShaKeyFor(KeyBytes);
    }
}
