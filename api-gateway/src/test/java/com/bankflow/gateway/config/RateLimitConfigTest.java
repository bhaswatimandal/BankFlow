package com.bankflow.gateway.config;

import static org.junit.jupiter.api.Assertions.*;

import java.net.InetSocketAddress;
import java.security.Principal;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchangeDecorator;

import reactor.core.publisher.Mono;

class RateLimitConfigTest {

    private final KeyResolver resolver =
            new RateLimitConfig().clientKeyResolver();

    @Test
    void shouldUseAuthenticatedPrincipalAsRateLimitKey() {
        Principal principal = () -> "customer-123";
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/accounts").build());
        exchange.getAttributes().put(
                org.springframework.web.server.ServerWebExchange.LOG_ID_ATTRIBUTE,
                "test");
        // Mock exchange principal is supplied through a decorated exchange.
        var authenticatedExchange = new org.springframework.web.server.ServerWebExchangeDecorator(exchange) {
            @Override
            public <T extends Principal> Mono<T> getPrincipal() {
                @SuppressWarnings("unchecked")
                T value = (T) principal;
                return Mono.just(value);
            }
        };

        assertEquals("customer-123", resolver.resolve(authenticatedExchange).block());
    }

    @Test
    void shouldFallbackToRemoteIpWhenPrincipalIsMissing() {
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/accounts")
                        .remoteAddress(new InetSocketAddress("192.0.2.10", 12345))
                        .build());

        assertEquals("192.0.2.10", resolver.resolve(exchange).block());
    }

    @Test
    void shouldUseUnknownClientWhenPrincipalAndRemoteAddressAreMissing() {
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/accounts").build());

        assertEquals("unknown-client", resolver.resolve(exchange).block());
    }
}
