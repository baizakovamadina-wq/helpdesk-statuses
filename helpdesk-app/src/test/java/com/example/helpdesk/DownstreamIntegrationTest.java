package com.example.helpdesk;

import io.micrometer.core.instrument.MeterRegistry;

import com.example.helpdesk.config.Application;
import com.example.helpdesk.handler.TicketService;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = Application.class)
@AutoConfigureMockMvc
@ActiveProfiles({"dev", "test"})
class DownstreamIntegrationTest {

    private static final AtomicInteger calls =
            new AtomicInteger();

    private static final AtomicInteger responseCode =
            new AtomicInteger(200);

    private static final AtomicInteger delay =
            new AtomicInteger(0);

    private static final AtomicReference<String> receivedId =
            new AtomicReference<>();

    private static final AtomicReference<String> receivedMethod =
            new AtomicReference<>();

    private static final HttpServer server = startServer();

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TicketService service;

    private static HttpServer startServer() {

        try {

            HttpServer server = HttpServer.create(
                    new InetSocketAddress("127.0.0.1", 0),
                    0
            );

            server.createContext("/notifications", exchange -> {

                calls.incrementAndGet();

                receivedMethod.set(
                        exchange.getRequestMethod()
                );

                receivedId.set(
                        exchange.getRequestHeaders()
                                .getFirst("X-Correlation-Id")
                );

                int status = responseCode.get();
                int wait = delay.get();

                try {

                    exchange.getRequestBody().readAllBytes();

                    if (wait > 0) {
                        Thread.sleep(wait);
                    }

                    exchange.sendResponseHeaders(status, -1);

                } catch (InterruptedException ex) {

                    Thread.currentThread().interrupt();

                } finally {

                    exchange.close();
                }
            });

            server.start();

            return server;

        } catch (IOException ex) {

            throw new IllegalStateException(ex);
        }
    }

    @DynamicPropertySource
    static void downstreamProperties(
            DynamicPropertyRegistry registry
    ) {

        registry.add(
                "app.downstream.base-url",
                () -> "http://127.0.0.1:"
                        + server.getAddress().getPort()
        );

        registry.add(
                "app.downstream.timeout",
                () -> "200ms"
        );
    }

    @BeforeEach
    void resetServer() {

        calls.set(0);
        responseCode.set(200);
        delay.set(0);
        receivedId.set(null);
        receivedMethod.set(null);
    }

    @AfterAll
    static void stopServer() {

        server.stop(0);
    }

    private UUID createTicket() {

        UUID id = UUID.randomUUID();

        String businessKey =
                "LAB6-" + id.toString().substring(0, 8);

        service.register(
                id,
                businessKey,
                "Downstream integration test"
        );

        return id;
    }

    private void startTicket(UUID id) throws Exception {

        mvc.perform(
                        post("/api/v1/tickets/{id}/start", id)
                                .with(jwt()
                                        .jwt(token ->
                                                token.subject("admin@helpdesk.example")
                                        )
                                        .authorities(
                                                new SimpleGrantedAuthority(
                                                        "ROLE_ADMIN"
                                                )
                                        ))
                                .header(
                                        "X-Correlation-Id",
                                        "lab6-integration-test"
                                )
                )
                .andExpect(status().isOk())
                .andExpect(header().string(
                        "X-Correlation-Id",
                        "lab6-integration-test"
                ))
                .andExpect(jsonPath("$.status")
                        .value("IN_PROGRESS"));
    }

    private void assertSaved(UUID id) {

        assertEquals(
                "IN_PROGRESS",
                service.findById(id).status()
        );
    }

    @Test
    void successfulNotification() throws Exception {

        UUID id = createTicket();

        startTicket(id);

        assertSaved(id);

        assertEquals(1, calls.get());

        assertEquals("POST", receivedMethod.get());

        assertEquals(
                "lab6-integration-test",
                receivedId.get()
        );
    }

    @Test
    void repeatedStartDoesNotSendAnotherNotification()
            throws Exception {

        UUID id = createTicket();

        startTicket(id);
        startTicket(id);

        assertSaved(id);

        assertEquals(1, calls.get());
    }

    @Test
    void downstream503DoesNotRollbackTicket()
            throws Exception {

        responseCode.set(503);

        UUID id = createTicket();

        startTicket(id);

        assertSaved(id);

        assertEquals(1, calls.get());
    }

    @Test
    void downstream400DoesNotRollbackTicket()
            throws Exception {

        responseCode.set(400);

        UUID id = createTicket();

        startTicket(id);

        assertSaved(id);

        assertEquals(1, calls.get());
    }

    @Test
    void downstream429DoesNotRollbackTicket()
            throws Exception {

        responseCode.set(429);

        UUID id = createTicket();

        startTicket(id);

        assertSaved(id);

        assertEquals(1, calls.get());
    }

    @Test
    void downstreamTimeoutDoesNotRollbackTicket()
            throws Exception {

        delay.set(1000);

        UUID id = createTicket();

        startTicket(id);

        assertSaved(id);

        assertEquals(1, calls.get());

        // Allow the delayed test-server request to finish
        // before the next test resets the server state.
        Thread.sleep(1100);
    }

    @Test
    void authenticationErrorUsesSameCorrelationId()
            throws Exception {

        mvc.perform(
                        post(
                                "/api/v1/tickets/{id}/start",
                                UUID.randomUUID()
                        )
                )
                .andExpect(status().isUnauthorized())
                .andExpect(result -> {

                    String id = result.getResponse()
                            .getHeader("X-Correlation-Id");

                    assertNotNull(id);

                    assertDoesNotThrow(
                            () -> UUID.fromString(id)
                    );

                    jsonPath("$.correlationId")
                            .value(id)
                            .match(result);
                });
    }

    @Test
    void authorizationErrorUsesSameCorrelationId()
            throws Exception {

        mvc.perform(
                        post(
                                "/api/v1/tickets/{id}/start",
                                UUID.randomUUID()
                        )
                                .with(jwt().authorities(
                                        new SimpleGrantedAuthority(
                                                "ROLE_EMPLOYEE"
                                        )
                                ))
                                .header(
                                        "X-Correlation-Id",
                                        "forbidden-test"
                                )
                )
                .andExpect(status().isForbidden())
                .andExpect(header().string(
                        "X-Correlation-Id",
                        "forbidden-test"
                ))
                .andExpect(jsonPath("$.correlationId")
                        .value("forbidden-test"));
    }

    @Test
    void actuatorHealthIsAvailable() throws Exception {

        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void actuatorInfoIsAvailable() throws Exception {

        mvc.perform(get("/actuator/info"))
                .andExpect(status().isOk());
    }

    @Test
    void sensitiveActuatorEndpointsAreNotExposed()
            throws Exception {

        mvc.perform(get("/actuator/env"))
                .andExpect(status().isNotFound());

        mvc.perform(get("/actuator/metrics"))
                .andExpect(status().isNotFound());

        mvc.perform(get("/actuator/heapdump"))
                .andExpect(status().isNotFound());
    }

    @Autowired
    private MeterRegistry meterRegistry;

    @Test
    void downstreamMetricsAreRecorded() throws Exception {

        long before = meterRegistry
                .find("http.client.requests")
                .timers()
                .stream()
                .mapToLong(timer -> timer.count())
                .sum();

        UUID id = createTicket();

        startTicket(id);

        long after = meterRegistry
                .find("http.client.requests")
                .timers()
                .stream()
                .mapToLong(timer -> timer.count())
                .sum();

        org.junit.jupiter.api.Assertions.assertTrue(
                after > before,
                "Downstream HTTP metrics must be recorded"
        );
    }
}