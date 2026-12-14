package com.example.helpdesk;

import com.example.helpdesk.config.Application;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = Application.class)
@AutoConfigureMockMvc
@ActiveProfiles({"dev", "test"})
class AnalyticsIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void adminCanViewOverview() throws Exception {

        mvc.perform(get("/api/v1/analytics/overview")
                .with(jwt().authorities(
                    new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.total").isNumber())
                .andExpect(jsonPath("$.summary.open").isNumber())
                .andExpect(jsonPath("$.summary.in_progress").isNumber())
                .andExpect(jsonPath("$.summary.resolved").isNumber())
                .andExpect(jsonPath("$.today.created").isNumber())
                .andExpect(jsonPath("$.today.resolved").isNumber())
                .andExpect(jsonPath("$.priorities").isArray())
                .andExpect(jsonPath("$.categories").isArray());
    }

    @Test
    void employeeCannotViewAnalytics() throws Exception {

        mvc.perform(get("/api/v1/analytics/overview")
                .with(jwt().authorities(
                    new SimpleGrantedAuthority("ROLE_EMPLOYEE"))))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/analytics/trends")
                .with(jwt().authorities(
                    new SimpleGrantedAuthority("ROLE_EMPLOYEE"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotViewAnalytics() throws Exception {

        mvc.perform(get("/api/v1/analytics/overview"))
                .andExpect(status().isUnauthorized());

        mvc.perform(get("/api/v1/analytics/trends"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void sevenDayTrendsReturnSevenRecords() throws Exception {

        mvc.perform(get("/api/v1/analytics/trends")
                .param("days", "7")
                .with(jwt().authorities(
                    new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$[0].day").exists())
                .andExpect(jsonPath("$[0].created").isNumber())
                .andExpect(jsonPath("$[0].resolved").isNumber());
    }

    @Test
    void extendedPeriodsReturnCorrectNumberOfRecords() throws Exception {

        for (int days : new int[]{30, 90}) {

            mvc.perform(get("/api/v1/analytics/trends")
                    .param("days", String.valueOf(days))
                    .with(jwt().authorities(
                        new SimpleGrantedAuthority("ROLE_ADMIN"))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(days));
        }
    }

    @Test
    void invalidPeriodReturnsBadRequest() throws Exception {

        mvc.perform(get("/api/v1/analytics/trends")
                .param("days", "15")
                .with(jwt().authorities(
                    new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isBadRequest());
    }
}
