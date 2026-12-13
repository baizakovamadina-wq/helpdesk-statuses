package com.example.helpdesk.security;

import com.example.helpdesk.persistence.HelpdeskUserEntity;
import com.example.helpdesk.persistence.HelpdeskUserRepository;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;

@Service
public class EmployeeAccountService {

    private final HelpdeskUserRepository repository;
    private final PasswordEncoder encoder;
    private final UserDetailsService users;
    private final SecureRandom random = new SecureRandom();

    public EmployeeAccountService(
            HelpdeskUserRepository repository,
            PasswordEncoder encoder,
            UserDetailsService users
    ) {
        this.repository = repository;
        this.encoder = encoder;
        this.users = users;
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public CreatedEmployee create(
            String firstName,
            String lastName,
            String email
    ) {
        email = email.trim().toLowerCase(Locale.ROOT);

        try {
            users.loadUserByUsername(email);
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already exists"
            );
        } catch (UsernameNotFoundException ignored) {
        }

        byte[] bytes = new byte[18];
        random.nextBytes(bytes);

        String temporaryPassword = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);

        HelpdeskUserEntity account = new HelpdeskUserEntity();

        account.setId(UUID.randomUUID());
        account.setFirstName(firstName.trim());
        account.setLastName(lastName.trim());
        account.setEmail(email);
        account.setPasswordHash(encoder.encode(temporaryPassword));
        account.setRole("EMPLOYEE");
        account.setEnabled(true);
        account.setMustChangePassword(true);

        try {
            repository.saveAndFlush(account);
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Account could not be created"
            );
        }

        return new CreatedEmployee(
                account.getId(),
                account.getFirstName(),
                account.getLastName(),
                account.getEmail(),
                temporaryPassword
        );
    }

    public record CreatedEmployee(
            UUID id,
            String firstName,
            String lastName,
            String email,
            String temporaryPassword
    ) {
    }
}
