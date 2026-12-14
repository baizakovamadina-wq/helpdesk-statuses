package com.example.helpdesk.security;

import com.example.helpdesk.persistence.HelpdeskUserRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;

import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter roles =
                new JwtGrantedAuthoritiesConverter();

        roles.setAuthoritiesClaimName("roles");
        roles.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(roles);

        return converter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityErrorHandler errors,
            JwtAuthenticationConverter converter,
            ObjectProvider<HelpdeskUserRepository> repositories
    ) throws Exception {

        http
                .csrf(AbstractHttpConfigurer::disable)

                .formLogin(AbstractHttpConfigurer::disable)

                .httpBasic(AbstractHttpConfigurer::disable)

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/login"
                        ).permitAll()

                        .requestMatchers(
                                "/actuator/health",
                                "/actuator/info",
                                "/actuator/env",
                                "/actuator/metrics",
                                "/actuator/heapdump",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**",
                                "/",
                                "/index.html", "/login.html", "/login.css", "/login.js", "/portal.js", "/requests.js", "/ticket-list.js", "/employees.js", "/password.js", "/profile.js", "/analytics.js",
                                "/style.css",
                                "/app.js",
                                "/favicon.ico"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/tickets/*/start", "/api/v1/tickets/*/resolve"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/tickets"
                        ).hasAnyRole("EMPLOYEE", "ADMIN")
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/tickets/all"
                        ).hasRole("ADMIN")


                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/tickets/*",
                                "/api/me"
                        ).hasAnyRole("EMPLOYEE", "ADMIN")

                        .requestMatchers(
    HttpMethod.POST,
    "/api/v1/employees"
).hasRole("ADMIN")

.requestMatchers(
    HttpMethod.POST,
    "/api/v1/auth/change-password"
).hasAnyRole("EMPLOYEE", "ADMIN")

.requestMatchers(
    HttpMethod.GET,
    "/api/v1/analytics/**"
).hasRole("ADMIN")

.anyRequest().denyAll()
                )

                .exceptionHandling(ex -> ex

                        .authenticationEntryPoint(
                                (request, response, exception) ->
                                        errors.writeError(
                                                request,
                                                response,
                                                401,
                                                "UNAUTHENTICATED",
                                                "valid token required"
                                        )
                        )

                        .accessDeniedHandler(
                                (request, response, exception) ->
                                        errors.writeError(
                                                request,
                                                response,
                                                403,
                                                "FORBIDDEN",
                                                "not allowed for your role"
                                        )
                        )
                )

                .oauth2ResourceServer(oauth -> oauth

                        .jwt(jwt ->
                                jwt.jwtAuthenticationConverter(converter)
                        )

                        .authenticationEntryPoint(
                                (request, response, exception) ->
                                        errors.writeError(
                                                request,
                                                response,
                                                401,
                                                "UNAUTHENTICATED",
                                                "valid token required"
                                        )
                        )

                        .accessDeniedHandler(
                                (request, response, exception) ->
                                        errors.writeError(
                                                request,
                                                response,
                                                403,
                                                "FORBIDDEN",
                                                "not allowed for your role"
                                        )
                        )
                );

        HelpdeskUserRepository repository = repositories.getIfAvailable();

        if (repository != null) {
            http.addFilterAfter(
                    new AccountAccessFilter(repository, errors),
                    BearerTokenAuthenticationFilter.class
            );
        } else if (http.getSharedObject(
                org.springframework.context.ApplicationContext.class
        ).getEnvironment().matchesProfiles("prod")) {
            throw new IllegalStateException(
                    "Account repository is required in production"
            );
        }

        return http.build();
    }
}