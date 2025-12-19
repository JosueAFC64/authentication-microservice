package cm.authenticationmicroservice.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record AuthResponse(
        @Schema(description = "Access Token for the authenticated user")
        String access_token,

        @Schema(description = "Refresh Token for the authenticated user")
        String refresh_token
) {
}
