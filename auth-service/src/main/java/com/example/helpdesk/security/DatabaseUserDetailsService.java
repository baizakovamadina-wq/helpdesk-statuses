package com.example.helpdesk.security;

import com.example.helpdesk.persistence.HelpdeskUserRepository;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.util.Locale;

public class DatabaseUserDetailsService implements UserDetailsService {

    private final HelpdeskUserRepository repository;
    private final UserDetailsService fallback;

    public DatabaseUserDetailsService(
            HelpdeskUserRepository repository,
            UserDetailsService fallback
    ) {
        this.repository = repository;
        this.fallback = fallback;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {

        String email = username.trim().toLowerCase(Locale.ROOT);

        return repository.findByEmail(email)
                .<UserDetails>map(DatabaseUserPrincipal::new)
                .orElseGet(() -> fallback.loadUserByUsername(email));
    }
}
