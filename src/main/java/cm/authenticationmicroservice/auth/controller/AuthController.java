package cm.authenticationmicroservice.auth.controller;

import cm.authenticationmicroservice.auth.dto.AuthResponse;
import cm.authenticationmicroservice.auth.dto.SignInRequest;
import cm.authenticationmicroservice.auth.dto.SignUpRequest;
import cm.authenticationmicroservice.auth.dto.TokenValidDto;
import cm.authenticationmicroservice.token.access.AccessTokenService;
import cm.authenticationmicroservice.user.dto.UserDto;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import cm.authenticationmicroservice.auth.service.AuthService;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

@Validated
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Endpoints for user authentication and token management")
public class AuthController {

    private final AuthService service;
    private final AccessTokenService accessTokenService;

    @Operation(summary = "Register a new user", description = "Creates a new user account with the provided details.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "User created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid input or user already exists")
    })
    @PostMapping("/register")
    public ResponseEntity<UserDto> register(@Valid @RequestBody SignUpRequest request) {
        UserDto newUser = service.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(newUser);
    }

    @Operation(summary = "Login user", description = "Authenticates a user and returns access and refresh tokens.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully authenticated"),
            @ApiResponse(responseCode = "403", description = "Invalid credentials")
    })
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody SignInRequest request) {
        AuthResponse authResponse = service.login(request);
        return ResponseEntity.ok().body(authResponse);
    }

    @Operation(summary = "Logout user", description = "Logs out the user by revoking the provided refresh token.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Successfully logged out")
    })
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader("Authorization") String refreshToken) {
        service.logout(refreshToken);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Refresh token", description = "Generates a new access token using a valid refresh token.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Token refreshed successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid refresh token")
    })
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refreshToken(@RequestHeader("Authorization") String refreshToken) {
        AuthResponse authResponse = service.refreshToken(refreshToken);
        return ResponseEntity.ok().body(authResponse);
    }

    @Operation(summary = "Get current user", description = "Retrieves the details of the currently authenticated user.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "User details retrieved successfully")
    })
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/me")
    public ResponseEntity<UserDto> getCurrentUser(@AuthenticationPrincipal UserDetails userDetails) {

        UserDto user = accessTokenService.getCurrentUser(userDetails.getUsername());
        return ResponseEntity.ok().body(user);
    }

    @Operation(summary = "Validate token", description = "Validates the provided access token.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Token is valid")
    })
    @SecurityRequirement(name = "Bearer Authentication")
    @GetMapping("/validate-token")
    public ResponseEntity<TokenValidDto> validateToken(@RequestHeader("Authorization") String token) {
        TokenValidDto dto = accessTokenService.validateAccessToken(token);
        return ResponseEntity.ok().body(dto);
    }

}
