package com.bankflow.gateway.exception;

import static org.junit.jupiter.api.Assertions.*;

import java.net.ConnectException;
import java.net.UnknownHostException;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ResponseStatusException;

class GatewayGlobalExceptionHandlerTest {

    private final GatewayGlobalExceptionHandler handler =
            new GatewayGlobalExceptionHandler();

    private MockServerWebExchange exchange() {
        return MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/accounts/123")
                        .header("X-Correlation-ID", "corr-123").build());
    }

    @Test
    void shouldMapConnectionFailureTo503() {
        var exchange = exchange();
        handler.handle(exchange, new ConnectException("connection refused")).block();

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exchange.getResponse().getStatusCode());
        String body = exchange.getResponse().getBodyAsString().block();
        assertTrue(body.contains("\"status\":503"));
        assertTrue(body.contains("Downstream service is unavailable"));
        assertTrue(body.contains("\"correlationId\":\"corr-123\""));
    }

    @Test
    void shouldMapUnknownHostTo503() {
        var exchange = exchange();
        handler.handle(exchange, new UnknownHostException("host unavailable")).block();

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exchange.getResponse().getStatusCode());
    }

    @Test
    void shouldMapTimeoutTo504() {
        var exchange = exchange();
        handler.handle(exchange, new TimeoutException("timed out")).block();

        assertEquals(HttpStatus.GATEWAY_TIMEOUT, exchange.getResponse().getStatusCode());
        assertTrue(exchange.getResponse().getBodyAsString().block()
                .contains("\"status\":504"));
    }

    @Test
    void shouldPreserveResponseStatusExceptionStatus() {
        var exchange = exchange();
        handler.handle(exchange, new ResponseStatusException(
                HttpStatus.NOT_FOUND, "not found")).block();

        assertEquals(HttpStatus.NOT_FOUND, exchange.getResponse().getStatusCode());
    }

    @Test
    void shouldReturn502ForUnknownException() {
        var exchange = exchange();
        handler.handle(exchange, new IllegalStateException("unexpected")).block();

        assertEquals(HttpStatus.BAD_GATEWAY, exchange.getResponse().getStatusCode());
        assertTrue(exchange.getResponse().getBodyAsString().block()
                .contains("\"status\":502"));
    }

    @Test
    void shouldNotWriteAgainWhenResponseAlreadyCommitted() {
        var exchange = exchange();
        exchange.getResponse().setComplete().block();

        assertThrows(RuntimeException.class,
                () -> handler.handle(exchange, new RuntimeException("late")).block());
    }
}
