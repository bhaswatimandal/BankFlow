
package com.bankflow.customerissue.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;

class RestClientConfigTest {

    private final RestClientConfig config = new RestClientConfig();

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void transactionRestClient_shouldCreateClient() {
        RestClient client =
                config.transactionRestClient("http://localhost:8081");

        assertNotNull(client);
    }

    @Test
    void accountRestClient_shouldCreateClient() {
        RestClient client =
                config.accountRestClient("http://localhost:8082");

        assertNotNull(client);
    }

    @Test
    void transactionRestClient_shouldAcceptBaseUrl() {
        assertDoesNotThrow(
                () -> config.transactionRestClient("http://localhost:8081")
        );
    }

    @Test
    void accountRestClient_shouldAcceptBaseUrl() {
        assertDoesNotThrow(
                () -> config.accountRestClient("http://localhost:8082")
        );
    }
}
