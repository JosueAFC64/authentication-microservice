package cm.authenticationmicroservice.token.passwordreset.controller;

import cm.authenticationmicroservice.token.passwordreset.dto.PasswordResetRequest;
import cm.authenticationmicroservice.token.passwordreset.service.PasswordResetService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

@Validated
@RestController
@RequestMapping("/password-reset")
@RequiredArgsConstructor
@Tag(name = "Password Reset", description = "Endpoints for password reset operations")
public class PasswordResetController {

    private final PasswordResetService service;

    @Operation(summary = "Request password reset", description = "Initiates a password reset process by sending an email with a reset token.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "202", description = "Password reset request accepted")
    })
    @PostMapping("/request")
    public ResponseEntity<Void> requestPasswordReset(@RequestParam String email) {
        service.requestPasswordReset(email);
        return ResponseEntity.accepted().build();
    }

    @Operation(summary = "Reset password", description = "Resets the user's password using a valid reset token.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Password successfully reset"),
            @ApiResponse(responseCode = "400", description = "Invalid token or password")
    })
    @PostMapping("/reset")
    public ResponseEntity<Void> newPassword(@Valid @RequestBody PasswordResetRequest request) {
        service.resetPassword(request);
        return ResponseEntity.noContent().build();
    }

}
