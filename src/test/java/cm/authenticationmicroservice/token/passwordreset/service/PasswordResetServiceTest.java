package cm.authenticationmicroservice.token.passwordreset.service;

import cm.authenticationmicroservice.email.EmailService;
import cm.authenticationmicroservice.token.passwordreset.dto.PasswordResetRequest;
import cm.authenticationmicroservice.token.passwordreset.model.PasswordResetToken;
import cm.authenticationmicroservice.token.passwordreset.repository.PasswordResetTokenRepository;
import cm.authenticationmicroservice.token.refresh.repository.RefreshTokenRepository;
import cm.authenticationmicroservice.user.model.User;
import cm.authenticationmicroservice.user.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordResetTokenRepository repository;
    @Mock
    private EmailService emailService;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @InjectMocks
    private PasswordResetService passwordResetService;

    @Test
    void requestPasswordReset_UserExists() {
        // given
        String email = "test@mail.com";
        User user = User.builder().email(email).build();

        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));

        // when
        passwordResetService.requestPasswordReset(email);

        // then
        verify(repository).save(any(PasswordResetToken.class));
        verify(emailService).sendPasswordResetEmail(eq(email), anyString());
    }

    @Test
    void requestPasswordReset_UserNotFound() {
        // given
        String email = "notfound@mail.com";
        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());

        // when
        passwordResetService.requestPasswordReset(email);

        // then
        verify(repository, never()).save(any());
        verify(emailService, never()).sendPasswordResetEmail(anyString(), anyString());
    }

    @Test
    void resetPassword_Success() {
        // given
        String token = "valid-token";
        String newPassword = "newPassword123!";
        
        User user = User.builder()
                .id(1L)
                .password("oldEncodedPassword")
                .build();
        
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .token(token)
                .user(user)
                .expiresAt(LocalDateTime.now().plusHours(1))
                .used(false)
                .build();
        
        PasswordResetRequest request = new PasswordResetRequest(token, newPassword);

        when(repository.findByToken(token)).thenReturn(Optional.of(resetToken));
        when(passwordEncoder.matches(newPassword, "oldEncodedPassword")).thenReturn(false);

        // when
        passwordResetService.resetPassword(request);

        // then
        assertEquals(newPassword, user.getPassword());
        verify(userRepository).save(user);
        verify(repository).save(resetToken);
        verify(refreshTokenRepository).revokeAllUserTokens(user.getId());
    }

    @Test
    void resetPassword_TokenNotFound() {
        // given
        PasswordResetRequest request = new PasswordResetRequest("invalid-token", "pass");
        when(repository.findByToken(request.token())).thenReturn(Optional.empty());

        // when & then
        assertThrows(EntityNotFoundException.class, () -> passwordResetService.resetPassword(request));
    }

    @Test
    void resetPassword_TokenExpired() {
        // given
        String token = "expired-token";
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .token(token)
                .expiresAt(LocalDateTime.now().minusHours(1))
                .used(false)
                .build();
        PasswordResetRequest request = new PasswordResetRequest(token, "pass");

        when(repository.findByToken(token)).thenReturn(Optional.of(resetToken));

        // when & then
        assertThrows(IllegalStateException.class, () -> passwordResetService.resetPassword(request));
    }

    @Test
    void resetPassword_SamePassword() {
        // given
        String token = "valid-token";
        String newPassword = "samePassword";
        
        User user = User.builder().password("encodedSamePassword").build();
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .token(token)
                .user(user)
                .expiresAt(LocalDateTime.now().plusHours(1))
                .used(false)
                .build();
        PasswordResetRequest request = new PasswordResetRequest(token, newPassword);

        when(repository.findByToken(token)).thenReturn(Optional.of(resetToken));
        when(passwordEncoder.matches(newPassword, "encodedSamePassword")).thenReturn(true);

        // when & then
        assertThrows(IllegalArgumentException.class, () -> passwordResetService.resetPassword(request));
    }
}
