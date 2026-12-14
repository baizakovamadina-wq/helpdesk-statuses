package com.example.helpdesk.security;

import java.util.List;

public record MeResponse(
        String username,
        List<String> authorities,
        String firstName,
        String lastName,
        boolean mustChangePassword,
        boolean passwordChangeAvailable
) {
    public MeResponse(
            String username,
            List<String> authorities
    ) {
        this(username, authorities, null, null, false, false);
    }
}
