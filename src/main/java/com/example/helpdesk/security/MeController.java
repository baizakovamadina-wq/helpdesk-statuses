package com.example.helpdesk.security;

import com.example.helpdesk.persistence.HelpdeskUserRepository;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MeController {

    private final ObjectProvider<HelpdeskUserRepository> repositories;

    public MeController(
            ObjectProvider<HelpdeskUserRepository> repositories
    ) {
        this.repositories = repositories;
    }

    @GetMapping("/api/me")
    public MeResponse me(Authentication authentication) {

        var authorities = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        var repository = repositories.getIfAvailable();

        if (repository != null) {
            var account = repository.findByEmail(
                    authentication.getName()
            );

            if (account.isPresent()) {
                var user = account.get();

                return new MeResponse(
                        user.getEmail(),
                        authorities,
                        user.getFirstName(),
                        user.getLastName(),
                        user.isMustChangePassword(),
                        true
                );
            }
        }

        return new MeResponse(
                authentication.getName(),
                authorities
        );
    }
}
