package cm.authenticationmicroservice.auth.service;

import cm.authenticationmicroservice.auth.dto.AuthResponse;
import cm.authenticationmicroservice.auth.dto.SignInRequest;
import cm.authenticationmicroservice.auth.dto.SignUpRequest;
import cm.authenticationmicroservice.user.dto.UserDto;
import cm.authenticationmicroservice.token.refresh.model.RefreshToken;
import cm.authenticationmicroservice.user.model.User;
import cm.authenticationmicroservice.token.refresh.repository.RefreshTokenRepository;
import cm.authenticationmicroservice.user.repository.UserRepository;
import cm.authenticationmicroservice.token.access.AccessTokenService;
import cm.authenticationmicroservice.token.refresh.service.RefreshTokenService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final AccessTokenService accessTokenService;
    private final RefreshTokenService refreshTokenService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserDetailsService userDetailsService;

    /**
     * Registers a new user.
     *
     * @param request the sign-up request containing user details
     * @return the registered user DTO
     * @throws IllegalArgumentException if the username or email already exists
     */
    @Transactional
    public UserDto register(SignUpRequest request) {
        validateDuplicateUser(request.username(), request.email());

        User user = User.builder()
                .username(request.username())
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .rol(formatRole(request.rol()))
                .build();

        userRepository.save(user);

        return toDto(user);
    }

    /**
     * Authenticates a user and generates access and refresh tokens.
     *
     * @param request the sign-in request containing credentials
     * @return the authentication response containing tokens
     * @throws UsernameNotFoundException if the user is not found
     */
    @Transactional
    public AuthResponse login(SignInRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new UsernameNotFoundException(
                        "User with email " + request.email() + " not found"));

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.email(),
                        request.password()));
        final String access_token = accessTokenService.createAccessToken(user);
        final String refresh_token = refreshTokenService.createRefreshToken(user);

        RevokeAllUserRefreshTokens(user);
        saveUserRefreshToken(user, refresh_token);

        return new AuthResponse(access_token, refresh_token);
    }

    /**
     * Logs out a user by revoking the refresh token.
     *
     * @param refreshToken the refresh token to revoke
     * @throws IllegalArgumentException if the token format is invalid
     */
    @Transactional
    public void logout(String refreshToken) {
        if (!refreshToken.startsWith("Bearer ")) {
            throw new IllegalArgumentException("Invalid token format");
        }

        String refresh_token = refreshToken.substring(7);

        refreshTokenService.revoke(refresh_token);
    }

    /**
     * Refreshes the access token using a valid refresh token.
     *
     * @param refreshToken the refresh token
     * @return the authentication response containing the new access token and the
     *         refresh token
     * @throws EntityNotFoundException  if the refresh token is not found
     * @throws IllegalArgumentException if the refresh token is invalid
     */
    public AuthResponse refreshToken(String refreshToken) {
        if (!refreshToken.startsWith("Bearer ")) {
            throw new IllegalArgumentException("Invalid token format");
        }

        String refresh_token = refreshToken.substring(7);

        RefreshToken storedToken = refreshTokenRepository.findByToken(refresh_token)
                .orElseThrow(() -> new EntityNotFoundException("Refresh token not found"));

        String username = refreshTokenService.extractUsername(refresh_token);
        UserDetails userDetails = userDetailsService.loadUserByUsername(username);

        boolean valid = refreshTokenService.validateRefreshToken(storedToken, userDetails);

        if (!valid) {
            throw new IllegalArgumentException("Invalid Refresh Token");
        }

        User user = storedToken.getUser();
        String new_access_token = accessTokenService.createAccessToken(user);

        return new AuthResponse(new_access_token, refresh_token);
    }

    private void RevokeAllUserRefreshTokens(final User user) {
        final List<RefreshToken> tokens = refreshTokenRepository.findByUser(user);

        tokens.forEach(token -> token.setRevoked(Boolean.TRUE));

        refreshTokenRepository.saveAll(tokens);
    }

    private void saveUserRefreshToken(User user, String refreshToken) {
        Date exp = refreshTokenService.getExpiration(refreshToken);

        LocalDateTime expiresAt = exp.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();

        final RefreshToken savedRefreshToken = RefreshToken.builder()
                .user(user)
                .token(refreshToken)
                .expiresAt(expiresAt)
                .build();

        refreshTokenRepository.save(savedRefreshToken);
    }

    private void validateDuplicateUser(String username, String email) {
        boolean existsByUsername = userRepository.existsByUsername(username);
        boolean existsByEmail = userRepository.existsByEmail(email);

        if (existsByUsername || existsByEmail) {
            throw new IllegalArgumentException("Username or email already exists");
        }
    }

    private UserDto toDto(User user) {
        return new UserDto(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRol());
    }

    private User.Roles formatRole(String role) {
        return switch (role) {
            case "ADMIN" -> User.Roles.ADMIN;
            case "USER" -> User.Roles.USER;
            default -> throw new IllegalStateException("Unexpected value: " + role);
        };
    }

}
