package cm.authenticationmicroservice.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record TokenValidDto(
        @Schema(description = "Indicates whether the token is valid", example = "true")
        Boolean valid,

        @Schema(description = "Username associated with the token", example = "juan.perez")
        String username,

        @Schema(description = "User role", example = "ADMIN")
        String rol,

        @Schema(description = "Token expiration date and time")
        LocalDateTime expiresAt
) {
}
