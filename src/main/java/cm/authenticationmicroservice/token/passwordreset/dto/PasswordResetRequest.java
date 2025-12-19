package cm.authenticationmicroservice.token.passwordreset.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PasswordResetRequest(
        @Schema(description = "Password reset token received via email")
        @NotBlank(message = "Token is required")
        String token,

        @Schema(
                description = "New password to replace the old one",
                example = "NewSecurePass123!@#",
                minLength = 12,
                maxLength = 64,
                pattern = "^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)(?=.*[@$!%*?&-])[A-Za-z\\d@$!%*?&-]{12,64}$"
        )
        @NotBlank(message = "New Password is required")
        @Size(min = 12, max = 64, message = "New Password must be between 12 and 64 characters")
        @Pattern(
                regexp = "^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)(?=.*[@$!%*?&-])[A-Za-z\\d@$!%*?&-]{12,64}$",
                message = "New Password must contain at least one uppercase letter, one lowercase letter, " +
                        "one number, and one special character"
        )
        String newPassword
) {
}
