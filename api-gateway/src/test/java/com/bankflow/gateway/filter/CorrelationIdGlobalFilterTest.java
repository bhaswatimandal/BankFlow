
package com.bankflow.gateway.filter;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

import reactor.core.publisher.Mono;

class CorrelationIdGlobalFilterTest {

    private final CorrelationIdGlobalFilter filter =
            new CorrelationIdGlobalFilter();

    private static final String CORRELATION_ID_HEADER =
            "X-Correlation-ID";

    @Test
    void shouldGenerateCorrelationIdAndPropagateItToDownstreamRequest() {

        MockServerWebExchange exchange =
                MockServerWebExchange.from(
                        MockServerHttpRequest.get("/api/v1/accounts").build());

        AtomicReference<String> downstreamCorrelationId =
                new AtomicReference<>();

        GatewayFilterChain chain = mutatedExchange -> {
            downstreamCorrelationId.set(
                    mutatedExchange.getRequest()
                            .getHeaders()
                            .getFirst(CORRELATION_ID_HEADER));

            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        String correlationId = downstreamCorrelationId.get();

        assertNotNull(correlationId);
        assertDoesNotThrow(() -> UUID.fromString(correlationId));
    }

    @Test
    void shouldAddSameCorrelationIdToResponseHeader() {

        MockServerWebExchange exchange =
                MockServerWebExchange.from(
                        MockServerHttpRequest.get("/api/v1/accounts").build());

        AtomicReference<String> downstreamCorrelationId =
                new AtomicReference<>();

        GatewayFilterChain chain = mutatedExchange -> {
            downstreamCorrelationId.set(
                    mutatedExchange.getRequest()
                            .getHeaders()
                            .getFirst(CORRELATION_ID_HEADER));

            return mutatedExchange.getResponse().setComplete();
        };

        filter.filter(exchange, chain).block();

        String responseCorrelationId =
                exchange.getResponse()
                        .getHeaders()
                        .getFirst(CORRELATION_ID_HEADER);

        assertNotNull(responseCorrelationId);
        assertEquals(downstreamCorrelationId.get(), responseCorrelationId);
    }

    @Test
    void shouldGenerateNewCorrelationIdInsteadOfUsingClientProvidedId() {

        MockServerWebExchange exchange =
                MockServerWebExchange.from(
                        MockServerHttpRequest.get("/api/v1/accounts")
                                .header(CORRELATION_ID_HEADER, "CLIENT-ID-123")
                                .build());

        AtomicReference<String> downstreamCorrelationId =
                new AtomicReference<>();

        GatewayFilterChain chain = mutatedExchange -> {
            downstreamCorrelationId.set(
                    mutatedExchange.getRequest()
                            .getHeaders()
                            .getFirst(CORRELATION_ID_HEADER));

            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        assertNotNull(downstreamCorrelationId.get());
        assertNotEquals("CLIENT-ID-123", downstreamCorrelationId.get());
        assertDoesNotThrow(
                () -> UUID.fromString(downstreamCorrelationId.get()));
    }
}
