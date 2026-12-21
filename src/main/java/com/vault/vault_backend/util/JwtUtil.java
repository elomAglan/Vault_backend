package com.vault.vault_backend.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/**
 * Création et lecture des JWT.
 *
 * <p>Deux familles de jetons, signées avec la même clé mais jamais interchangeables :
 * <ul>
 *   <li><b>dashboard</b> (comptes SecureVault) : enregistrés en base et vérifiés par {@code JwtAuthFilter} ;</li>
 *   <li><b>SDK</b> (utilisateurs des applications clientes) : portent le type {@code sdk_access}
 *       et l'identifiant du projet ({@code pid}), vérifiés par {@code /sdk/admin/verify-token}.</li>
 * </ul>
 */
@Component
public class JwtUtil {

    public static final String CLAIM_TYPE = "typ";
    public static final String CLAIM_PROJECT_ID = "pid";
    public static final String TYPE_SDK_ACCESS = "sdk_access";
    public static final String TYPE_SDK_REFRESH = "sdk_refresh";

    private static final int MIN_SECRET_BYTES = 32;

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.access-token.expiration}")
    private long accessTokenExpiration;

    @Value("${jwt.refresh-token.expiration}")
    private long refreshTokenExpiration;

    private SecretKey signingKey;

    /** Refuse de démarrer avec une clé trop courte (HMAC-SHA256 exige 256 bits). */
    @PostConstruct
    void init() {
        byte[] bytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "JWT_SECRET doit contenir au moins " + MIN_SECRET_BYTES + " octets (openssl rand -base64 48)");
        }
        signingKey = Keys.hmacShaKeyFor(bytes);
    }

    // ===================== GÉNÉRATION (dashboard) =====================

    public String generateAccessToken(String email, String role) {
        return buildToken(email, Map.of("role", role), accessTokenExpiration);
    }

    public String generateRefreshToken(String email) {
        return buildToken(email, Map.of(), refreshTokenExpiration);
    }

    // ===================== GÉNÉRATION (SDK) =====================

    public String generateSdkAccessToken(String email, Long projectId) {
        return buildToken(email, sdkClaims(TYPE_SDK_ACCESS, projectId), accessTokenExpiration);
    }

    public String generateSdkRefreshToken(String email, Long projectId) {
        return buildToken(email, sdkClaims(TYPE_SDK_REFRESH, projectId), refreshTokenExpiration);
    }

    /** Durée de vie d'un jeton d'accès, en secondes (champ {@code expiresIn} des réponses). */
    public long getAccessTokenTtlSeconds() {
        return accessTokenExpiration / 1000;
    }

    private Map<String, Object> sdkClaims(String type, Long projectId) {
        Map<String, Object> claims = new HashMap<>();
        claims.put(CLAIM_TYPE, type);
        claims.put(CLAIM_PROJECT_ID, projectId);
        claims.put("role", "USER");
        return claims;
    }

    private String buildToken(String email, Map<String, Object> extraClaims, long expiration) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .claims(extraClaims)
                .subject(email)
                .id(UUID.randomUUID().toString()) // unicité : deux jetons émis la même seconde restent distincts
                .issuedAt(new Date(now))
                .expiration(new Date(now + expiration))
                .signWith(signingKey)
                .compact();
    }

    // ===================== VALIDATION =====================

    public boolean isTokenValid(String token, String email) {
        final String extractedEmail = extractEmail(token);
        return extractedEmail.equals(email) && !isTokenExpired(token);
    }

    public boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    // ===================== EXTRACTION =====================

    public String extractEmail(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public String extractRole(String token) {
        return extractAllClaims(token).get("role", String.class);
    }

    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        return claimsResolver.apply(extractAllClaims(token));
    }

    /**
     * Vérifie la signature et l'expiration, puis renvoie le contenu du jeton.
     *
     * @throws io.jsonwebtoken.JwtException si le jeton est invalide ou expiré
     */
    public Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
