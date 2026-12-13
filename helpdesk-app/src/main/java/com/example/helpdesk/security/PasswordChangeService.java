package com.example.helpdesk.security;

import com.example.helpdesk.persistence.HelpdeskUserEntity;
import com.example.helpdesk.persistence.HelpdeskUserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;

@Service
public class PasswordChangeService {

    private final HelpdeskUserRepository repository;
    private final PasswordEncoder encoder;

    public PasswordChangeService(
            HelpdeskUserRepository repository,
            PasswordEncoder encoder
    ) {
        this.repository = repository;
        this.encoder = encoder;
    }

    @Transactional
    public void changePassword(
            String email,
            long expectedVersion,
            String currentPassword,
            String newPassword
    ) {

        HelpdeskUserEntity account = repository.findByEmailForUpdate(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Account not found"
                ));

        if (account.getCredentialVersion() != expectedVersion) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Session expired. Please log in again"
            );
        }

        if (!account.isEnabled()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Account is disabled"
            );
        }

        if (!encoder.matches(
                currentPassword,
                account.getPasswordHash()
        )) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Current password is incorrect"
            );
        }

        if (newPassword.length() < 12 ||
                newPassword.getBytes(StandardCharsets.UTF_8).length > 72 ||
                newPassword.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must contain at least 12 characters and no more than 72 bytes"
            );
        }

        if (encoder.matches(newPassword, account.getPasswordHash())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "New password must be different"
            );
        }

        account.setPasswordHash(encoder.encode(newPassword));
        account.setMustChangePassword(false);
        account.setCredentialVersion(
                account.getCredentialVersion() + 1
        );

        repository.saveAndFlush(account);
    }
}
