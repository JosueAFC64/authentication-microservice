package cm.authenticationmicroservice.user.dto;

import cm.authenticationmicroservice.user.model.User;
import io.swagger.v3.oas.annotations.media.Schema;

public record UserDto(
        @Schema(
                description = "Unique identifier of the user",
                example = "123"
        )
        Long id,

        @Schema(
                description = "Username of the user",
                example = "john_doe"
        )
        String username,

        @Schema(
                description = "Email address of the user",
                example = "john.doe@example.com",
                format = "email"
        )
        String email,

        @Schema(
                description = "Role assigned to the user",
                implementation = User.Roles.class
        )
        User.Roles rol
) {
}