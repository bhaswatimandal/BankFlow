package com.bankflow.gateway.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.net.ConnectException;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

import com.bankflow.gateway.ApiGatewayApplication;
import com.bankflow.gateway.exception.GatewayGlobalExceptionHandler;

@SpringBootTest(
	    classes = ApiGatewayApplication.class,
	    webEnvironment = SpringBootTest.WebEnvironment.MOCK,
	    properties = {
	        "bankflow.jwt.secret=VGhpc0lzQVN1ZmZpY2llbnRseUxvbmdTZWNyZXRLZXlGb3JCYW5rRmxvdw==",
	        "bankflow.jwt.issuer=bankflow-auth"
	    }
	)
class GatewayErrorHandlingIntegrationTest {

    @Autowired
    private GatewayGlobalExceptionHandler exceptionHandler;

    @Test
    void shouldProduceStandard503ResponseForDownstreamConnectionFailure() {
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/accounts").build());

        exceptionHandler.handle(exchange, new ConnectException("refused")).block();

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exchange.getResponse().getStatusCode());
        assertTrue(exchange.getResponse().getBodyAsString().block()
                .contains("\"status\":503"));
    }

    @Test
    void shouldProduceStandard504ResponseForDownstreamTimeout() {
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/transactions").build());

        exceptionHandler.handle(exchange, new TimeoutException("timeout")).block();

        assertEquals(HttpStatus.GATEWAY_TIMEOUT, exchange.getResponse().getStatusCode());
        assertTrue(exchange.getResponse().getBodyAsString().block()
                .contains("\"status\":504"));
    }
}
