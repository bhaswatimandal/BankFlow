package com.bankflow.gateway.security;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.access.AccessDeniedException;

class GatewaySecurityErrorHandlerTest {

    private final GatewaySecurityErrorHandler handler =
            new GatewaySecurityErrorHandler();

    @Test
    void shouldReturn401JsonForAuthenticationFailure() {
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/accounts")
                        .header("X-Correlation-ID", "test-correlation")
                        .build());

        handler.commence(exchange, new BadCredentialsException("invalid")).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
        assertEquals("application/json",
                exchange.getResponse().getHeaders().getContentType().toString());
        assertEquals("test-correlation",
                exchange.getResponse().getHeaders().getFirst("X-Correlation-ID"));

        String body = exchange.getResponse().getBodyAsString().block();
        assertNotNull(body);
        assertTrue(body.contains("\"status\":401"));
        assertTrue(body.contains("\"error\":\"Unauthorized\""));
        assertTrue(body.contains("\"path\":\"/api/v1/accounts\""));
    }

    @Test
    void shouldReturn403JsonForAccessDenied() {
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/fraud/evaluate").build());

        handler.handle(exchange, new AccessDeniedException("denied")).block();

        assertEquals(HttpStatus.FORBIDDEN, exchange.getResponse().getStatusCode());
        String body = exchange.getResponse().getBodyAsString().block();
        assertTrue(body.contains("\"status\":403"));
        assertTrue(body.contains("\"error\":\"Forbidden\""));
        assertTrue(body.contains("/api/v1/fraud/evaluate"));
        assertNotNull(exchange.getResponse().getHeaders()
                .getFirst("X-Correlation-ID"));
    }

    @Test
    void shouldPreserveProvidedCorrelationIdForForbiddenResponse() {
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/restricted")
                        .header("X-Correlation-ID", "known-id").build());

        handler.handle(exchange, new AccessDeniedException("denied")).block();

        assertEquals("known-id", exchange.getResponse().getHeaders()
                .getFirst("X-Correlation-ID"));
        assertTrue(exchange.getResponse().getBodyAsString().block()
                .contains("\"correlationId\":\"known-id\""));
    }
}
