
package com.bankflow.customerissue.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AIResponseGuardrailServiceTest {

    private PiiDetectionService piiDetectionService;
    private PiiMaskingService piiMaskingService;
    private AIResponseGuardrailService guardrailService;

    @BeforeEach
    void setUp() {
        piiDetectionService = mock(PiiDetectionService.class);
        piiMaskingService = mock(PiiMaskingService.class);

        guardrailService = new AIResponseGuardrailService(
                piiDetectionService,
                piiMaskingService);
    }

    @Test
    void validateAndSanitize_shouldReturnFallbackWhenResponseIsNull() {
        String result = guardrailService.validateAndSanitize(null);

        assertTrue(result.contains("couldn't safely generate a response"));
        verifyNoInteractions(piiDetectionService, piiMaskingService);
    }

    @Test
    void validateAndSanitize_shouldReturnFallbackWhenResponseIsBlank() {
        String result = guardrailService.validateAndSanitize("   ");

        assertTrue(result.contains("couldn't safely generate a response"));
        verifyNoInteractions(piiDetectionService, piiMaskingService);
    }

    @Test
    void validateAndSanitize_shouldRejectPasswordExposure() {
        String result = guardrailService.validateAndSanitize(
                "Your password is secret123");

        assertTrue(result.contains("couldn't safely generate a response"));
        verifyNoInteractions(piiDetectionService, piiMaskingService);
    }

    @Test
    void validateAndSanitize_shouldRejectPinExposure() {
        String result = guardrailService.validateAndSanitize(
                "Your PIN: 1234");

        assertTrue(result.contains("couldn't safely generate a response"));
    }

    @Test
    void validateAndSanitize_shouldRejectOtpExposure() {
        String result = guardrailService.validateAndSanitize(
                "Your OTP is 123456");

        assertTrue(result.contains("couldn't safely generate a response"));
    }

    @Test
    void validateAndSanitize_shouldRejectBearerToken() {
        String result = guardrailService.validateAndSanitize(
                "Use Bearer abc123token");

        assertTrue(result.contains("couldn't safely generate a response"));
    }

    @Test
    void validateAndSanitize_shouldMaskPiiWhenDetected() {
        String response = "Contact test@example.com";

        when(piiDetectionService.containsPii(response)).thenReturn(true);
        when(piiMaskingService.mask(response))
                .thenReturn("Contact [MASKED]");

        String result = guardrailService.validateAndSanitize(response);

        assertEquals("Contact [MASKED]", result);

        verify(piiDetectionService).containsPii(response);
        verify(piiMaskingService).mask(response);
    }

    @Test
    void validateAndSanitize_shouldReturnOriginalResponseWhenSafe() {
        String response = "Please contact official BankFlow support.";

        when(piiDetectionService.containsPii(response)).thenReturn(false);

        String result = guardrailService.validateAndSanitize(response);

        assertEquals(response, result);

        verify(piiDetectionService).containsPii(response);
        verifyNoInteractions(piiMaskingService);
    }
}
