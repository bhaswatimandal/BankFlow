package com.bankflow.gateway.integration;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.web.reactive.server.WebTestClient;

import com.bankflow.gateway.ApiGatewayApplication;

@SpringBootTest(
    classes = ApiGatewayApplication.class,
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
        "bankflow.jwt.secret=VGhpc0lzQVN1ZmZpY2llbnRseUxvbmdTZWNyZXRLZXlGb3JCYW5rRmxvdw==",
        "bankflow.jwt.issuer=bankflow-auth"
    })
class GatewaySecurityIntegrationTest {

    @LocalServerPort
    private int port;

    private WebTestClient webTestClient;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        webTestClient = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();
    }

    @Test
    void shouldRejectProtectedEndpointWithoutJwt() {
        webTestClient.get()
                .uri("/api/v1/fraud/evaluate")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().exists("X-Correlation-ID")
                .expectBody()
                .jsonPath("$.status").isEqualTo(401);
    }

    @Test
    void shouldAllowHealthEndpointWithoutJwt() {
        webTestClient.get()
                .uri("/actuator/health")
                .exchange()
                .expectStatus().is2xxSuccessful();
    }
}
