package com.bankflow.gateway.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.RouteLocator;

import com.bankflow.gateway.ApiGatewayApplication;

@SpringBootTest(
    classes = ApiGatewayApplication.class,
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
        "bankflow.jwt.secret=VGhpc0lzQVN1ZmZpY2llbnRseUxvbmdTZWNyZXRLZXlGb3JCYW5rRmxvdw==",
        "bankflow.jwt.issuer=bankflow-auth",
        "spring.data.redis.host=localhost",
        "spring.data.redis.port=6379"
    })
class GatewayRoutingIntegrationTest {

    @Autowired
    private RouteLocator routeLocator;

    @Test
    void shouldRegisterAllExpectedBusinessAndAuthRoutes() {
        Set<String> routeIds = routeLocator.getRoutes()
                .map(route -> route.getId())
                .collect(Collectors.toSet())
                .block();

        assertNotNull(routeIds);
        assertTrue(routeIds.containsAll(Set.of(
                "auth-login",
                "auth-register",
                "account-service",
                "transaction-service",
                "fraud-service",
                "customer-issue-service",
                "customer-assistant-service",
                "notification-service")));
    }
}
