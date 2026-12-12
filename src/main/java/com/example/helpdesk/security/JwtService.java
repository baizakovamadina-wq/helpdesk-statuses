package com.example.helpdesk.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class JwtService {

    private final JwtEncoder encoder;
    private final JwtProperties properties;

    public JwtService(
            JwtEncoder encoder,
            JwtProperties properties
    ) {
        this.encoder = encoder;
        this.properties = properties;
    }

    public String generateToken(Authentication authentication) {

        Instant now = Instant.now();

        List<String> roles = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .filter(role -> role.startsWith("ROLE_"))
                .map(role -> role.substring(5))
                .toList();

        JwtClaimsSet.Builder builder = JwtClaimsSet.builder()
                .issuer(properties.issuer())
                .issuedAt(now)
                .expiresAt(now.plus(properties.ttl()))
                .subject(authentication.getName())
                .claim("roles", roles);

        if (authentication.getPrincipal()
                instanceof DatabaseUserPrincipal account) {

            builder.claim(
                    "credentialVersion",
                    account.getCredentialVersion()
            );

            builder.claim(
                    "mustChangePassword",
                    account.isMustChangePassword()
            );
        }

        JwtClaimsSet claims = builder.build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        return encoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }

    public long getExpiresIn() {
        return properties.ttl().toSeconds();
    }
}
