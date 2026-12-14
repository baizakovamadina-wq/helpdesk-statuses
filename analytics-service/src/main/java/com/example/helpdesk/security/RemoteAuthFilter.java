package com.example.helpdesk.security;

import com.example.helpdesk.client.AuthSessionClient;
import com.example.helpdesk.filter.CorrelationFilter;
import com.example.helpdesk.handler.ApiError;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

public class RemoteAuthFilter extends OncePerRequestFilter {

    private final AuthSessionClient client;
    private final ObjectMapper mapper;

    public RemoteAuthFilter(
            AuthSessionClient client,
            ObjectMapper mapper
    ) {
        this.client = client;
        this.mapper = mapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getServletPath().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain
    ) throws ServletException, IOException {

        String header = request.getHeader("Authorization");

        if (header == null || !header.startsWith("Bearer ")
                || header.substring(7).isBlank()) {
            reject(response, 401, "UNAUTHENTICATED",
                    "Bearer token required");
            return;
        }

        try {
            var session = client.validate(
                    header.substring(7),
                    CorrelationFilter.correlation()
            );

            if (session == null || !session.valid()
                    || session.username() == null
                    || session.username().isBlank()
                    || session.authorities() == null
                    || session.authorities().size() != 1
                    || !Set.of("ROLE_ADMIN", "ROLE_EMPLOYEE")
                           .contains(session.authorities().get(0))) {

                reject(response, 401, "INVALID_SESSION",
                        "Invalid session");
                return;
            }

            var authorities = session.authorities()
                    .stream()
                    .map(SimpleGrantedAuthority::new)
                    .toList();

            var authentication =
                    new UsernamePasswordAuthenticationToken(
                            session.username(),
                            null,
                            authorities
                    );

            var context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);

        } catch (RestClientResponseException ex) {

            int status = ex.getStatusCode().value();

            if (status == 401 || status == 403) {
                reject(response, status, "ACCESS_DENIED",
                        "Session rejected by Auth Service");
            } else {
                reject(response, 503, "AUTH_UNAVAILABLE",
                        "Authentication service unavailable");
            }
            return;

        } catch (RestClientException ex) {
            reject(response, 503, "AUTH_UNAVAILABLE",
                    "Authentication service unavailable");
            return;
        }

        chain.doFilter(request, response);
    }

    private void reject(
            HttpServletResponse response,
            int status,
            String code,
            String message
    ) throws IOException {

        SecurityContextHolder.clearContext();

        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        mapper.writeValue(
                response.getWriter(),
                new ApiError(
                        code,
                        message,
                        CorrelationFilter.correlation()
                )
        );
    }
}
