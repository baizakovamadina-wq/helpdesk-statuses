package com.example.helpdesk.config;

import com.example.helpdesk.domain.Rule;
import com.example.helpdesk.domain.TransitionRule;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TicketDomainConfig {

    @Bean
    public Rule ticketRule() {
        return new TransitionRule();
    }
}
