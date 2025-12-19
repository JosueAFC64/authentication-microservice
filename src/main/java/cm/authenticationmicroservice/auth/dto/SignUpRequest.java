package cm.authenticationmicroservice.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignUpRequest(
        @Schema(
                description = "Username for the new account",
                example = "john_doe_123",
                minLength = 4,
                maxLength = 32,
                pattern = "^[a-zA-Z0-9._-]+$"
        )
        @NotBlank(message = "Username is required")
        @Size(min = 4, max = 32, message = "Username must be between 4 and 32 characters")
        @Pattern(
                regexp = "^[a-zA-Z0-9._-]+$",
                message = "Username can only contain letters, numbers, dots, underscores, and hyphens"
        )
        String username,

        @Schema(
                description = "Email address for the new account",
                example = "user@example.com",
                format = "email"
        )
        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        String email,

        @Schema(
                description = "Password for the new account",
                example = "SecurePass123!@#",
                minLength = 12,
                maxLength = 64,
                pattern = "^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)(?=.*[@$!%*?&-])[A-Za-z\\d@$!%*?&-]{12,64}$"
        )
        @NotBlank(message = "Password is required")
        @Size(min = 12, max = 64, message = "Password must be between 12 and 64 characters")
        @Pattern(
                regexp = "^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)(?=.*[@$!%*?&-])[A-Za-z\\d@$!%*?&-]{12,64}$",
                message = "Password must contain at least one uppercase letter, one lowercase letter, " +
                        "one number, and one special character"
        )
        String password,

        @Schema(
                description = "Role assigned to the user",
                example = "USER",
                allowableValues = {"USER", "ADMIN"}  // Si tienes roles específicos
        )
        @NotBlank(message = "Rol is required")
        String rol
) {
}
