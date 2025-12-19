package cm.authenticationmicroservice.token.refresh.service;

import cm.authenticationmicroservice.token.refresh.model.RefreshToken;
import cm.authenticationmicroservice.token.refresh.repository.RefreshTokenRepository;
import cm.authenticationmicroservice.user.model.User;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    @Value("${application.security.jwt.secret-key}")
    private String secretKey;
    @Value("${application.security.jwt.refresh.expiration}")
    private long jwtExpiration;

    private final RefreshTokenRepository repository;

    /**
     * Creates a new refresh token for the user.
     *
     * @param user the user
     * @return the generated refresh token
     */
    public String createRefreshToken(final User user) {
        return Jwts.builder()
                .claims(Map.of(
                        "rol", user.getRol()))
                .subject(user.getEmail())
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + jwtExpiration))
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * Validates a refresh token.
     *
     * @param token       the refresh token entity
     * @param userDetails the user details
     * @return true if valid, false otherwise
     */
    public boolean validateRefreshToken(final RefreshToken token, UserDetails userDetails) {
        final String username = extractUsername(token.getToken());
        return username.equals(userDetails.getUsername()) && !isTokenExpired(token.getToken()) && !token.getRevoked();
    }

    /**
     * Revokes a refresh token.
     *
     * @param token the refresh token string
     * @throws IllegalArgumentException if the token is not found
     */
    @Transactional
    public void revoke(final String token) {
        RefreshToken refreshToken = repository.findByToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Refresh token no encontrado"));

        refreshToken.setRevoked(Boolean.TRUE);

        repository.save(refreshToken);
    }

    /**
     * Retrieves the expiration date of the token.
     *
     * @param token the refresh token
     * @return the expiration date
     */
    public Date getExpiration(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getExpiration();
    }

    /**
     * Scheduled task to clean up expired tokens.
     */
    @Scheduled(fixedDelay = 10800000)
    @Transactional
    public void cleanupExpiredTokens() {
        LocalDateTime now = LocalDateTime.now();

        repository.deleteByExpiresAtBefore(now);
    }

    /**
     * Extracts the username from the token.
     *
     * @param token the refresh token
     * @return the username (email)
     */
    public String extractUsername(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    private boolean isTokenExpired(String token) {
        return getExpiration(token).before(new Date());
    }

    private SecretKey getSigningKey() {
        final byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
