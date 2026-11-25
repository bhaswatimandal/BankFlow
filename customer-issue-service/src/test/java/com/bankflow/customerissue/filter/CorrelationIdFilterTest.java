
package com.bankflow.customerissue.filter;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.UUID;

import jakarta.servlet.FilterChain;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CorrelationIdFilterTest {

    private CorrelationIdFilter filter;

    @BeforeEach
    void setUp() {
        filter = new CorrelationIdFilter();
        MDC.clear();
    }

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    void doFilterInternal_shouldAddCorrelationIdToResponseHeader() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        String correlationId = response.getHeader("X-Correlation-ID");

        assertNotNull(correlationId);
        assertDoesNotThrow(() -> UUID.fromString(correlationId));

        verify(chain).doFilter(request, response);
    }

    @Test
    void doFilterInternal_shouldGenerateUniqueCorrelationIds() throws Exception {
        MockHttpServletRequest request1 = new MockHttpServletRequest();
        MockHttpServletResponse response1 = new MockHttpServletResponse();

        MockHttpServletRequest request2 = new MockHttpServletRequest();
        MockHttpServletResponse response2 = new MockHttpServletResponse();

        filter.doFilter(request1, response1, mock(FilterChain.class));
        filter.doFilter(request2, response2, mock(FilterChain.class));

        assertNotEquals(
                response1.getHeader("X-Correlation-ID"),
                response2.getHeader("X-Correlation-ID"));
    }

    @Test
    void doFilterInternal_shouldClearMdcAfterRequest() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {
            assertNotNull(MDC.get("correlationId"));
        });

        assertNull(MDC.get("correlationId"));
    }

    @Test
    void doFilterInternal_shouldClearMdcWhenChainThrowsException() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThrows(
                IllegalStateException.class,
                () -> filter.doFilter(request, response, (req, res) -> {
                    throw new IllegalStateException("Request failed");
                }));

        assertNull(MDC.get("correlationId"));
    }
}
