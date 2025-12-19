package cm.authenticationmicroservice.token.passwordreset.service;

import cm.authenticationmicroservice.email.EmailService;
import cm.authenticationmicroservice.token.passwordreset.dto.PasswordResetRequest;
import cm.authenticationmicroservice.token.passwordreset.model.PasswordResetToken;
import cm.authenticationmicroservice.token.passwordreset.repository.PasswordResetTokenRepository;
import cm.authenticationmicroservice.token.refresh.repository.RefreshTokenRepository;
import cm.authenticationmicroservice.user.model.User;
import cm.authenticationmicroservice.user.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository repository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenRepository refreshTokenRepository;

    /**
     * Initiates the password reset process by generating a token and sending an
     * email.
     *
     * @param email the user's email address
     */
    @Transactional
    public void requestPasswordReset(String email) {
        User user = userRepository.findByEmail(email)
                .orElse(null);

        if (user != null) {
            String passwordResetToken = createPasswordResetToken();
            savePasswordResetToken(user, passwordResetToken);

            emailService.sendPasswordResetEmail(email, passwordResetToken);
        }
    }

    /**
     * Resets the user's password using the provided token and new password.
     *
     * @param request the password reset request containing the token and new
     *                password
     * @throws EntityNotFoundException  if the token is not found
     * @throws IllegalStateException    if the token is expired or used
     * @throws IllegalArgumentException if the new password is the same as the old
     *                                  password
     */
    @Transactional
    public void resetPassword(PasswordResetRequest request) {
        PasswordResetToken passwordResetToken = repository.findByToken(request.token())
                .orElseThrow(() -> new EntityNotFoundException("Password reset token not found"));

        validatePasswordResetToken(passwordResetToken);

        User user = passwordResetToken.getUser();

        if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
            throw new IllegalArgumentException("New Password is the same as the Old Password");
        }

        user.setPassword(request.newPassword());

        refreshTokenRepository.revokeAllUserTokens(user.getId());

        userRepository.save(user);
        repository.save(passwordResetToken);
    }

    private void validatePasswordResetToken(PasswordResetToken token) {
        boolean isPasswordResetTokenExpired = token.getExpiresAt().isBefore(LocalDateTime.now());
        boolean isPasswordResetTokenUsed = token.getUsed();

        if (isPasswordResetTokenExpired || isPasswordResetTokenUsed) {
            throw new IllegalStateException("Password Reset Token already expired or used");
        }
    }

    private String createPasswordResetToken() {
        return UUID.randomUUID().toString();
    }

    private void savePasswordResetToken(User user, String token) {
        PasswordResetToken passwordResetToken = PasswordResetToken.builder()
                .token(token)
                .expiresAt(LocalDateTime.now().plusHours(1))
                .user(user)
                .build();

        repository.save(passwordResetToken);
    }

}
