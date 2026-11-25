package com.bankflow.gateway.filter;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

import reactor.core.publisher.Mono;

class GatewayDownstreamResponseFilterTest {

    private final GatewayDownstreamResponseFilter filter =
            new GatewayDownstreamResponseFilter();

    @Test
    void shouldConvertDownstream5xxToStandardJson() {
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/accounts/1")
                        .header("X-Correlation-ID", "corr-5xx").build());

        filter.filter(exchange, decoratedExchange -> {
            var response = decoratedExchange.getResponse();
            response.setStatusCode(HttpStatus.INTERNAL_SERVER_ERROR);
            DataBuffer buffer = response.bufferFactory().wrap(
                    "internal details".getBytes());
            return response.writeWith(Mono.just(buffer));
        }).block();

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, exchange.getResponse().getStatusCode());
        assertEquals(MediaType.APPLICATION_JSON,
                exchange.getResponse().getHeaders().getContentType());
        String body = exchange.getResponse().getBodyAsString().block();
        assertTrue(body.contains("\"status\":500"));
        assertTrue(body.contains("Downstream service returned an error"));
        assertFalse(body.contains("internal details"));
        assertEquals("corr-5xx", exchange.getResponse().getHeaders()
                .getFirst("X-Correlation-ID"));
    }

    @Test
    void shouldNotRewriteSuccessfulDownstreamResponse() {
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/accounts/1").build());

        filter.filter(exchange, decoratedExchange -> {
            var response = decoratedExchange.getResponse();
            response.setStatusCode(HttpStatus.OK);
            return response.writeWith(Mono.just(
                    response.bufferFactory().wrap("success".getBytes())));
        }).block();

        assertEquals(HttpStatus.OK, exchange.getResponse().getStatusCode());
        assertEquals("success", exchange.getResponse().getBodyAsString().block());
    }

    @Test
    void shouldCreateStandardBodyWhenRateLimiterCompletes429WithoutBody() {
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/accounts").build());

        filter.filter(exchange, decoratedExchange -> {
            decoratedExchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
            return decoratedExchange.getResponse().setComplete();
        }).block();

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, exchange.getResponse().getStatusCode());
        String body = exchange.getResponse().getBodyAsString().block();
        assertTrue(body.contains("\"status\":429"));
        assertTrue(body.contains("Request limit exceeded"));
    }
}
