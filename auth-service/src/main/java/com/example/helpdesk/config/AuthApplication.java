package com.example.helpdesk.config;

import com.example.helpdesk.persistence.HelpdeskUserEntity;
import com.example.helpdesk.security.JwtProperties;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = "com.example.helpdesk")
@EntityScan(basePackageClasses = HelpdeskUserEntity.class)
@EnableJpaRepositories(basePackages = "com.example.helpdesk.persistence")
@EnableConfigurationProperties(JwtProperties.class)
public class AuthApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthApplication.class, args);
    }
}
