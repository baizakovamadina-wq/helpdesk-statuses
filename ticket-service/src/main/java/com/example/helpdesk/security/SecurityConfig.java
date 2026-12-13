package com.example.helpdesk.security;

import com.example.helpdesk.client.AuthSessionClient;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            AuthSessionClient client,
            ObjectMapper mapper
    ) throws Exception {

        http
            .csrf(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable)
            .requestCache(AbstractHttpConfigurer::disable)

            .sessionManagement(session ->
                session.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )

            .exceptionHandling(errors -> errors
                .authenticationEntryPoint((req, res, ex) ->
                    res.setStatus(401))
                .accessDeniedHandler((req, res, ex) ->
                    res.setStatus(403))
            )

            .authorizeHttpRequests(auth -> auth

                .requestMatchers(
                    "/actuator/health",
                    "/actuator/info"
                ).permitAll()

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/v1/tickets/all"
                ).hasRole("ADMIN")

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/v1/tickets/*/start",
                    "/api/v1/tickets/*/resolve"
                ).hasRole("ADMIN")

                .requestMatchers(
                    HttpMethod.POST,
                    "/api/v1/tickets"
                ).hasAnyRole("EMPLOYEE", "ADMIN")

                .requestMatchers(
                    HttpMethod.GET,
                    "/api/v1/tickets/my",
                    "/api/v1/tickets/*"
                ).hasAnyRole("EMPLOYEE", "ADMIN")

                .requestMatchers(HttpMethod.GET, "/internal/tickets/snapshot").permitAll()
                .anyRequest().denyAll()
            )

            .addFilterBefore(
                new RemoteAuthFilter(client, mapper),
                UsernamePasswordAuthenticationFilter.class
            );

        return http.build();
    }
}

