package com.example.helpdesk.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

@Configuration
@Profile("prod")
public class ProdUsersConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories
                .createDelegatingPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(
            PasswordEncoder encoder,
            @Value("${CSS_ADMIN_EMAIL}") String adminEmail,
            @Value("${CSS_ADMIN_PASSWORD}") String adminPassword,
            @Value("${CSS_EMPLOYEE_EMAIL}") String employeeEmail,
            @Value("${CSS_EMPLOYEE_PASSWORD}") String employeePassword
    ) {
        return new InMemoryUserDetailsManager(
                User.withUsername(adminEmail)
                        .password(encoder.encode(adminPassword))
                        .roles("ADMIN")
                        .build(),
                User.withUsername(employeeEmail)
                        .password(encoder.encode(employeePassword))
                        .roles("EMPLOYEE")
                        .build()
        );
    }
}
