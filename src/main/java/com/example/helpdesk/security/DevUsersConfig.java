package com.example.helpdesk.security;

import com.example.helpdesk.persistence.HelpdeskUserRepository;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

@Configuration
@Profile("dev")
public class DevUsersConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories
                .createDelegatingPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(
            PasswordEncoder passwordEncoder,
            HelpdeskUserRepository repository
    ) {

        UserDetails employee = User.builder()
                .username("employee@helpdesk.example")
                .password(passwordEncoder.encode("employee123"))
                .roles("EMPLOYEE")
                .build();

        UserDetails admin = User.builder()
                .username("admin@helpdesk.example")
                .password(passwordEncoder.encode("admin123"))
                .roles("ADMIN")
                .build();

        return new DatabaseUserDetailsService(
                repository,
                new InMemoryUserDetailsManager(employee, admin)
        );
    }
}
