package cm.authenticationmicroservice.token.access;

import cm.authenticationmicroservice.auth.dto.TokenValidDto;
import cm.authenticationmicroservice.user.dto.UserDto;
import cm.authenticationmicroservice.user.model.User;
import cm.authenticationmicroservice.user.repository.UserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AccessTokenService {

    @Value("${application.security.jwt.secret-key}")
    private String secretKey;
    @Value("${application.security.jwt.access.expiration}")
    private long jwtExpiration;

    private final UserRepository userRepository;

    /**
     * Creates a new access token for the given user.
     *
     * @param user the user for whom the token is created
     * @return the generated access token
     */
    public String createAccessToken(final User user) {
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
     * Validates an access token and retrieves its details.
     *
     * @param token the access token
     * @return a DTO containing validity status and token details
     * @throws IllegalArgumentException if the token format is invalid
     */
    public TokenValidDto validateAccessToken(final String token) {
        if (!token.startsWith("Bearer ")) {
            throw new IllegalArgumentException("Invalid token format");
        }

        String access_token = token.substring(7);

        try {
            Claims claims = extractAllClaims(access_token);

            String username = claims.getSubject();
            String rol = claims.get("rol", String.class);
            LocalDateTime expiresAt = claims.getExpiration()
                    .toInstant()
                    .atZone(ZoneId.systemDefault())
                    .toLocalDateTime();

            boolean valid = !isTokenExpired(access_token);

            return toTokenValidDto(valid, username, rol, expiresAt);
        } catch (Exception e) {
            return toTokenValidDto(Boolean.FALSE, null, null, null);
        }

    }

    /**
     * Extracts all claims from the token.
     *
     * @param token the access token
     * @return the claims
     */
    public Claims extractAllClaims(final String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * Retrieves the expiration date of the token.
     *
     * @param token the access token
     * @return the expiration date
     */
    public Date getExpiration(final String token) {
        return extractAllClaims(token).getExpiration();
    }

    /**
     * retrieves the current user based on the username.
     *
     * @param username the username (email)
     * @return the user DTO
     * @throws UsernameNotFoundException if the user is not found
     */
    @Transactional(readOnly = true)
    public UserDto getCurrentUser(final String username) {
        final User user = userRepository.findByEmail(username)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario con email: " + username + " no encontrado"));

        return new UserDto(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRol());
    }

    /**
     * Checks if the token is valid for the given user.
     *
     * @param token       the access token
     * @param userDetails the user details
     * @return true if valid, false otherwise
     */
    public boolean isTokenValid(final String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return username.equals(userDetails.getUsername()) && !isTokenExpired(token);
    }

    /**
     * Extracts the username from the token.
     *
     * @param token the access token
     * @return the username (email)
     */
    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    private boolean isTokenExpired(String token) {
        return getExpiration(token).before(new Date());
    }

    private SecretKey getSigningKey() {
        final byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    private TokenValidDto toTokenValidDto(Boolean valid, String username, String rol, LocalDateTime expiresAt) {
        return new TokenValidDto(valid, username, rol, expiresAt);
    }

}
