package cm.authenticationmicroservice.token.refresh.service;

import cm.authenticationmicroservice.token.refresh.model.RefreshToken;
import cm.authenticationmicroservice.token.refresh.repository.RefreshTokenRepository;
import cm.authenticationmicroservice.user.model.User;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Encoders;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository repository;

    @InjectMocks
    private RefreshTokenService refreshTokenService;

    private final String SECRET_KEY = Encoders.BASE64.encode(Jwts.SIG.HS256.key().build().getEncoded());
    private final long EXPIRATION = 3600000; // 1 hour

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(refreshTokenService, "secretKey", SECRET_KEY);
        ReflectionTestUtils.setField(refreshTokenService, "jwtExpiration", EXPIRATION);
    }

    @Test
    void createRefreshToken() {
        // given
        User user = User.builder()
                .email("test@mail.com")
                .rol(User.Roles.USER)
                .build();

        // when
        String token = refreshTokenService.createRefreshToken(user);

        // then
        assertNotNull(token);
        String username = refreshTokenService.extractUsername(token);
        assertEquals("test@mail.com", username);
    }

    @Test
    void validateRefreshToken_Valid() {
        // given
        User user = User.builder()
                .email("test@mail.com")
                .rol(User.Roles.USER)
                .build();
        String tokenString = refreshTokenService.createRefreshToken(user);
        RefreshToken refreshToken = RefreshToken.builder()
                .token(tokenString)
                .revoked(false)
                .build();
        
        UserDetails userDetails = mock(UserDetails.class);
        when(userDetails.getUsername()).thenReturn("test@mail.com");

        // when
        boolean isValid = refreshTokenService.validateRefreshToken(refreshToken, userDetails);

        // then
        assertTrue(isValid);
    }

    @Test
    void validateRefreshToken_Revoked() {
        // given
        User user = User.builder()
                .email("test@mail.com")
                .rol(User.Roles.USER)
                .build();
        String tokenString = refreshTokenService.createRefreshToken(user);
        RefreshToken refreshToken = RefreshToken.builder()
                .token(tokenString)
                .revoked(true)
                .build();
        
        UserDetails userDetails = mock(UserDetails.class);
        when(userDetails.getUsername()).thenReturn("test@mail.com");

        // when
        boolean isValid = refreshTokenService.validateRefreshToken(refreshToken, userDetails);

        // then
        assertFalse(isValid);
    }

    @Test
    void revoke_Success() {
        // given
        String tokenString = "valid.token";
        RefreshToken refreshToken = RefreshToken.builder()
                .token(tokenString)
                .revoked(false)
                .build();
        
        when(repository.findByToken(tokenString)).thenReturn(Optional.of(refreshToken));

        // when
        refreshTokenService.revoke(tokenString);

        // then
        assertTrue(refreshToken.getRevoked());
        verify(repository).save(refreshToken);
    }

    @Test
    void revoke_NotFound() {
        // given
        String tokenString = "invalid.token";
        when(repository.findByToken(tokenString)).thenReturn(Optional.empty());

        // when & then
        assertThrows(IllegalArgumentException.class, () -> refreshTokenService.revoke(tokenString));
    }

    @Test
    void cleanupExpiredTokens() {
        // when
        refreshTokenService.cleanupExpiredTokens();

        // then
        verify(repository).deleteByExpiresAtBefore(any(LocalDateTime.class));
    }
}
