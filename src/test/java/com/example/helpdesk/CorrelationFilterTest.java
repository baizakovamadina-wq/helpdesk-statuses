package com.example.helpdesk;

import com.example.helpdesk.filter.CorrelationFilter;

import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CorrelationFilterTest {

    private final CorrelationFilter filter =
            new CorrelationFilter();

    @Test
    void shouldPreserveValidCorrelationId() throws Exception {

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        request.addHeader(
                "X-Correlation-Id",
                "desk-4421"
        );

        filter.doFilter(request, response, (req, res) -> {

            assertEquals(
                    "desk-4421",
                    MDC.get("correlationId")
            );
        });

        assertEquals(
                "desk-4421",
                response.getHeader("X-Correlation-Id")
        );

        assertNull(MDC.get("correlationId"));
    }

    @Test
    void shouldGenerateCorrelationIdWhenMissing()
            throws Exception {

        assertGeneratedId(null);
    }

    @Test
    void shouldReplaceBlankCorrelationId()
            throws Exception {

        assertGeneratedId("   ");
    }

    @Test
    void shouldReplaceTooLongCorrelationId()
            throws Exception {

        assertGeneratedId("a".repeat(65));
    }

    @Test
    void shouldReplaceCorrelationIdWithWhitespace()
            throws Exception {

        assertGeneratedId("invalid id");
    }

    private void assertGeneratedId(String input)
            throws Exception {

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        if (input != null) {
            request.addHeader(
                    "X-Correlation-Id",
                    input
            );
        }

        filter.doFilter(request, response, (req, res) -> {

            String id = MDC.get("correlationId");

            assertNotNull(id);

            assertDoesNotThrow(
                    () -> UUID.fromString(id)
            );

            assertEquals(
                    id,
                    response.getHeader("X-Correlation-Id")
            );
        });

        String generated =
                response.getHeader("X-Correlation-Id");

        assertNotNull(generated);
        assertNotEquals(input, generated);
        assertNull(MDC.get("correlationId"));
    }
}