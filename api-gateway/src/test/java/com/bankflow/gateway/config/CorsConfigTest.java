package com.bankflow.gateway.config;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;

class CorsConfigTest {

    private final CorsConfigurationSource source =
            new CorsConfig().corsConfigurationSource();

    @Test
    void shouldAllowReactFrontendOrigin() {
        CorsConfiguration config = source.getCorsConfiguration(
                MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/accounts").build()));

        assertNotNull(config);
        assertTrue(config.getAllowedOrigins().contains("http://localhost:5173"));
    }

    @Test
    void shouldAllowConfiguredHttpMethods() {
        CorsConfiguration config = source.getCorsConfiguration(
                MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/accounts").build()));

        assertTrue(config.getAllowedMethods().containsAll(
                java.util.List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")));
    }

    @Test
    void shouldAllowAndExposeCorrelationIdHeader() {
        CorsConfiguration config = source.getCorsConfiguration(
                MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/accounts").build()));

        assertTrue(config.getAllowedHeaders().contains("X-Correlation-ID"));
        assertTrue(config.getExposedHeaders().contains("X-Correlation-ID"));
    }

    @Test
    void shouldAllowCredentialsAndSetMaxAge() {
        CorsConfiguration config = source.getCorsConfiguration(
                MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/accounts").build()));

        assertTrue(config.getAllowCredentials());
        assertEquals(3600L, config.getMaxAge());
    }
}
