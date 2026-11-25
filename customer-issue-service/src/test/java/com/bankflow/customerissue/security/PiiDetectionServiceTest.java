
package com.bankflow.customerissue.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PiiDetectionServiceTest {

    private PiiMaskingService piiMaskingService;
    private PiiDetectionService piiDetectionService;

    @BeforeEach
    void setUp() {
        piiMaskingService = mock(PiiMaskingService.class);
        piiDetectionService = new PiiDetectionService(piiMaskingService);
    }

    @Test
    void containsPii_shouldReturnFalseWhenInputIsNull() {
        assertFalse(piiDetectionService.containsPii(null));
        verifyNoInteractions(piiMaskingService);
    }

    @Test
    void containsPii_shouldReturnFalseWhenInputIsBlank() {
        assertFalse(piiDetectionService.containsPii("   "));
        verifyNoInteractions(piiMaskingService);
    }

    @Test
    void containsPii_shouldReturnTrueWhenMaskingChangesInput() {
        when(piiMaskingService.mask("Email test@example.com"))
                .thenReturn("Email [MASKED]");

        assertTrue(piiDetectionService.containsPii(
                "Email test@example.com"));
    }

    @Test
    void containsPii_shouldReturnFalseWhenMaskingDoesNotChangeInput() {
        String input = "General banking question";

        when(piiMaskingService.mask(input)).thenReturn(input);

        assertFalse(piiDetectionService.containsPii(input));
    }

    @Test
    void containsPii_shouldCallMaskingServiceOnce() {
        String input = "My phone number is 9876543210";

        when(piiMaskingService.mask(input))
                .thenReturn("My phone number is [MASKED]");

        piiDetectionService.containsPii(input);

        verify(piiMaskingService).mask(input);
    }
}
