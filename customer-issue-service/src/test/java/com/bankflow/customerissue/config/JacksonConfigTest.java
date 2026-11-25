
package com.bankflow.customerissue.config;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;

class JacksonConfigTest {

    @Test
    void objectMapper_shouldReturnObjectMapperBean() {
        JacksonConfig config = new JacksonConfig();

        ObjectMapper objectMapper = config.objectMapper();

        assertNotNull(objectMapper);
    }

    @Test
    void objectMapper_shouldReturnNewInstanceWhenCalledAgain() {
        JacksonConfig config = new JacksonConfig();

        ObjectMapper first = config.objectMapper();
        ObjectMapper second = config.objectMapper();

        assertNotNull(first);
        assertNotNull(second);
        assertNotSame(first, second);
    }
}
