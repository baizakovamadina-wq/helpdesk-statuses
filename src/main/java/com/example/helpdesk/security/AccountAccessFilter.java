package com.example.helpdesk.security;

import com.example.helpdesk.persistence.HelpdeskUserRepository;
import com.example.helpdesk.persistence.HelpdeskUserEntity;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class AccountAccessFilter extends OncePerRequestFilter {

    private final HelpdeskUserRepository repository;
    private final SecurityErrorHandler errors;

    public AccountAccessFilter(
            HelpdeskUserRepository repository,
            SecurityErrorHandler errors
    ) {
        this.repository = repository;
        this.errors = errors;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain
    ) throws ServletException, IOException {

        var authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (!(authentication instanceof JwtAuthenticationToken token)) {
            chain.doFilter(request, response);
            return;
        }

        var account = repository.findByEmail(token.getName());

        Object version = token.getToken()
                .getClaims().get("credentialVersion");

        if (account.isEmpty()) {

            if (version != null) {
                reject(request, response);
                return;
            }

            chain.doFilter(request, response);
            return;
        }

        HelpdeskUserEntity user = account.get();

        if (!user.isEnabled()
                || !(version instanceof Number number)
                || number.longValue() != user.getCredentialVersion()) {

            reject(request, response);
            return;
        }

        boolean roleMatches = token.getAuthorities().size() == 1
                && token.getAuthorities().stream().anyMatch(
                    authority -> authority.getAuthority()
                        .equals("ROLE_" + user.getRole())
                );

        if (!roleMatches) {
            reject(request, response);
            return;
        }

        String path = request.getServletPath();

        boolean allowed =
                ("GET".equals(request.getMethod())
                    && "/api/me".equals(path))
                || ("POST".equals(request.getMethod())
                    && "/api/v1/auth/change-password".equals(path));

        if (user.isMustChangePassword() && !allowed) {

            errors.writeError(
                    request,
                    response,
                    403,
                    "PASSWORD_CHANGE_REQUIRED",
                    "Change your temporary password first"
            );

            return;
        }

        chain.doFilter(request, response);
    }

    private void reject(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {

        SecurityContextHolder.clearContext();

        errors.writeError(
                request,
                response,
                401,
                "INVALID_SESSION",
                "Please log in again"
        );
    }
}
