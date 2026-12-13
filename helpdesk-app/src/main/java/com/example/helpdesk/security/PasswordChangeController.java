package com.example.helpdesk.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class PasswordChangeController {

    private final PasswordChangeService service;

    public PasswordChangeController(
            PasswordChangeService service
    ) {
        this.service = service;
    }

    @PostMapping("/change-password")
    public ResponseEntity<Void> changePassword(
            Authentication authentication,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        if (!(authentication instanceof
                org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken token)
                || !(token.getToken().getClaims()
                    .get("credentialVersion") instanceof Number version)) {
            return ResponseEntity.status(403).build();
        }

        service.changePassword(
                authentication.getName(),
                version.longValue(),
                request.currentPassword(),
                request.newPassword()
        );

        return ResponseEntity.noContent().build();
    }

    public record ChangePasswordRequest(
            @NotBlank @Size(max = 72)
            String currentPassword,

            @NotBlank @Size(min = 12, max = 72)
            String newPassword
    ) {
    }
}
