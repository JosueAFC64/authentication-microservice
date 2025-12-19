package cm.authenticationmicroservice.token.access;

import cm.authenticationmicroservice.auth.dto.TokenValidDto;
import cm.authenticationmicroservice.user.dto.UserDto;
import cm.authenticationmicroservice.user.model.User;
import cm.authenticationmicroservice.user.repository.UserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Encoders;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccessTokenServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AccessTokenService accessTokenService;

    private final String SECRET_KEY = Encoders.BASE64.encode(Jwts.SIG.HS256.key().build().getEncoded());
    private final long EXPIRATION = 3600000; // 1 hour

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(accessTokenService, "secretKey", SECRET_KEY);
        ReflectionTestUtils.setField(accessTokenService, "jwtExpiration", EXPIRATION);
    }

    @Test
    void createAccessToken() {
        // given
        User user = User.builder()
                .email("test@mail.com")
                .rol(User.Roles.USER)
                .build();

        // when
        String token = accessTokenService.createAccessToken(user);

        // then
        assertNotNull(token);
        Claims claims = accessTokenService.extractAllClaims(token);
        assertEquals("test@mail.com", claims.getSubject());
        assertEquals("USER", claims.get("rol"));
    }

    @Test
    void validateAccessToken_Valid() {
        // given
        User user = User.builder()
                .email("test@mail.com")
                .rol(User.Roles.USER)
                .build();
        String token = accessTokenService.createAccessToken(user);
        String bearerToken = "Bearer " + token;

        // when
        TokenValidDto result = accessTokenService.validateAccessToken(bearerToken);

        // then
        assertTrue(result.valid());
        assertEquals("test@mail.com", result.username());
        assertEquals("USER", result.rol());
    }

    @Test
    void validateAccessToken_InvalidFormat() {
        // given
        String invalidToken = "InvalidToken";

        // when & then
        assertThrows(IllegalArgumentException.class, () -> accessTokenService.validateAccessToken(invalidToken));
    }

    @Test
    void validateAccessToken_ExpiredOrInvalid() {
        // given
        String invalidToken = "Bearer invalid.token.string";

        // when
        TokenValidDto result = accessTokenService.validateAccessToken(invalidToken);

        // then
        assertFalse(result.valid());
        assertNull(result.username());
    }

    @Test
    void getCurrentUser_Success() {
        // given
        String email = "test@mail.com";
        User user = User.builder()
                .id(1L)
                .email(email)
                .username("testuser")
                .rol(User.Roles.USER)
                .build();

        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));

        // when
        UserDto result = accessTokenService.getCurrentUser(email);

        // then
        assertNotNull(result);
        assertEquals(email, result.email());
        assertEquals("testuser", result.username());
    }

    @Test
    void getCurrentUser_NotFound() {
        // given
        String email = "notfound@mail.com";
        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());

        // when & then
        assertThrows(UsernameNotFoundException.class, () -> accessTokenService.getCurrentUser(email));
    }

    @Test
    void isTokenValid_Success() {
        // given
        User user = User.builder()
                .email("test@mail.com")
                .rol(User.Roles.USER)
                .build();
        String token = accessTokenService.createAccessToken(user);
        UserDetails userDetails = mock(UserDetails.class);
        when(userDetails.getUsername()).thenReturn("test@mail.com");

        // when
        boolean isValid = accessTokenService.isTokenValid(token, userDetails);

        // then
        assertTrue(isValid);
    }
}
