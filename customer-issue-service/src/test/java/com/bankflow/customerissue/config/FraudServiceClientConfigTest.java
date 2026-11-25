
package com.bankflow.customerissue.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;

class FraudServiceClientConfigTest {

    private final FraudServiceClientConfig config =
            new FraudServiceClientConfig();

    @AfterEach
    void clearSecurityContext() {
        org.springframework.security.core.context.SecurityContextHolder
                .clearContext();
    }

    @Test
    void fraudRestClient_shouldCreateClient() {
        RestClient client =
                config.fraudRestClient("http://localhost:8083");

        assertNotNull(client);
    }

    @Test
    void fraudRestClient_shouldAcceptConfiguredBaseUrl() {
        assertDoesNotThrow(
                () -> config.fraudRestClient("http://localhost:8083")
        );
    }

    @Test
    void fraudRestClient_shouldCreateIndependentClients() {
        RestClient first =
                config.fraudRestClient("http://localhost:8083");

        RestClient second =
                config.fraudRestClient("http://localhost:8084");

        assertNotNull(first);
        assertNotNull(second);
        assertNotSame(first, second);
    }
}
