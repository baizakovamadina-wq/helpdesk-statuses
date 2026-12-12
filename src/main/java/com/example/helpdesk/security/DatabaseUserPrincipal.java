package com.example.helpdesk.security;

import com.example.helpdesk.persistence.HelpdeskUserEntity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import java.util.List;

public class DatabaseUserPrincipal extends User {

    private final long credentialVersion;
    private final boolean mustChangePassword;

    public DatabaseUserPrincipal(HelpdeskUserEntity account) {
        super(
                account.getEmail(),
                account.getPasswordHash(),
                account.isEnabled(),
                true,
                true,
                true,
                List.of(new SimpleGrantedAuthority(
                        "ROLE_" + account.getRole()
                ))
        );

        this.credentialVersion = account.getCredentialVersion();
        this.mustChangePassword = account.isMustChangePassword();
    }

    public long getCredentialVersion() {
        return credentialVersion;
    }

    public boolean isMustChangePassword() {
        return mustChangePassword;
    }
}
