package cm.authenticationmicroservice.services;

import cm.authenticationmicroservice.auth.dto.AuthResponse;
import cm.authenticationmicroservice.auth.dto.SignInRequest;
import cm.authenticationmicroservice.auth.dto.SignUpRequest;
import cm.authenticationmicroservice.auth.service.AuthService;
import cm.authenticationmicroservice.token.access.AccessTokenService;
import cm.authenticationmicroservice.token.refresh.model.RefreshToken;
import cm.authenticationmicroservice.token.refresh.repository.RefreshTokenRepository;
import cm.authenticationmicroservice.token.refresh.service.RefreshTokenService;
import cm.authenticationmicroservice.user.dto.UserDto;
import cm.authenticationmicroservice.user.model.User;
import cm.authenticationmicroservice.user.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Collections;
import java.util.Date;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private AccessTokenService accessTokenService;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private UserDetailsService userDetailsService;

    @InjectMocks
    private AuthService authService;

    @Test
    void register() {
        // given
        SignUpRequest request = new SignUpRequest(
                "testuser",
                "test@mail.com",
                "Password123!",
                "USER"
        );

        when(passwordEncoder.encode("Password123!"))
                .thenReturn("encodedPassword");

        // when
        UserDto response = authService.register(request);

        // then
        assertNotNull(response);
        assertEquals("testuser", response.username());
        assertEquals("test@mail.com", response.email());

        verify(passwordEncoder).encode("Password123!");
    }

    @Test
    void login_Success() {
        // given
        SignInRequest request = new SignInRequest("test@mail.com", "Password123!");
        User user = User.builder()
                .email("test@mail.com")
                .username("testuser")
                .password("encodedPassword")
                .rol(User.Roles.USER)
                .build();
        
        String accessToken = "access.token";
        String refreshToken = "refresh.token";
        Date expirationDate = new Date();

        when(userRepository.findByEmail(request.email())).thenReturn(Optional.of(user));
        when(accessTokenService.createAccessToken(user)).thenReturn(accessToken);
        when(refreshTokenService.createRefreshToken(user)).thenReturn(refreshToken);
        when(refreshTokenRepository.findByUser(user)).thenReturn(Collections.emptyList());
        when(refreshTokenService.getExpiration(refreshToken)).thenReturn(expirationDate);

        // when
        AuthResponse response = authService.login(request);

        // then
        assertNotNull(response);
        assertEquals(accessToken, response.access_token());
        assertEquals(refreshToken, response.refresh_token());

        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void login_UserNotFound() {
        // given
        SignInRequest request = new SignInRequest("test@mail.com", "Password123!");
        
        when(userRepository.findByEmail(request.email())).thenReturn(Optional.empty());

        // when & then
        assertThrows(UsernameNotFoundException.class, () -> authService.login(request));
        
        verify(authenticationManager, never()).authenticate(any());
    }

    @Test
    void logout() {
        // given
        String refreshToken = "refresh.token";

        // when
        authService.logout(refreshToken);

        // then
        verify(refreshTokenService).revoke(refreshToken);
    }

    @Test
    void refreshToken_Success() {
        // given
        String refreshTokenStr = "valid.refresh.token";
        String newAccessToken = "new.access.token";
        String username = "testuser";
        
        User user = User.builder().username(username).build();
        RefreshToken storedToken = RefreshToken.builder()
                .token(refreshTokenStr)
                .user(user)
                .build();
        
        UserDetails userDetails = mock(UserDetails.class);

        when(refreshTokenRepository.findByToken(refreshTokenStr)).thenReturn(Optional.of(storedToken));
        when(refreshTokenService.extractUsername(refreshTokenStr)).thenReturn(username);
        when(userDetailsService.loadUserByUsername(username)).thenReturn(userDetails);
        when(refreshTokenService.validateRefreshToken(storedToken, userDetails)).thenReturn(true);
        when(accessTokenService.createAccessToken(user)).thenReturn(newAccessToken);

        // when
        AuthResponse response = authService.refreshToken(refreshTokenStr);

        // then
        assertNotNull(response);
        assertEquals(newAccessToken, response.access_token());
        assertEquals(refreshTokenStr, response.refresh_token());
    }

    @Test
    void refreshToken_TokenNotFound() {
        // given
        String refreshTokenStr = "invalid.refresh.token";
        
        when(refreshTokenRepository.findByToken(refreshTokenStr)).thenReturn(Optional.empty());

        // when & then
        assertThrows(EntityNotFoundException.class, () -> authService.refreshToken(refreshTokenStr));
    }

    @Test
    void refreshToken_InvalidToken() {
        // given
        String refreshTokenStr = "invalid.refresh.token";
        String username = "testuser";
        
        RefreshToken storedToken = RefreshToken.builder().token(refreshTokenStr).build();
        UserDetails userDetails = mock(UserDetails.class);

        when(refreshTokenRepository.findByToken(refreshTokenStr)).thenReturn(Optional.of(storedToken));
        when(refreshTokenService.extractUsername(refreshTokenStr)).thenReturn(username);
        when(userDetailsService.loadUserByUsername(username)).thenReturn(userDetails);
        when(refreshTokenService.validateRefreshToken(storedToken, userDetails)).thenReturn(false);

        // when & then
        assertThrows(IllegalArgumentException.class, () -> authService.refreshToken(refreshTokenStr));
    }
}
