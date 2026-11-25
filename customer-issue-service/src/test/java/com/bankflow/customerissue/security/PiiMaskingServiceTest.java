
package com.bankflow.customerissue.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PiiMaskingServiceTest {

    private PiiMaskingService piiMaskingService;

    @BeforeEach
    void setUp() {
        piiMaskingService = new PiiMaskingService();
    }

    @Test
    void mask_shouldReturnNullWhenInputIsNull() {
        assertNull(piiMaskingService.mask(null));
    }

    @Test
    void mask_shouldReturnBlankInputUnchanged() {
        assertEquals("   ", piiMaskingService.mask("   "));
    }

    @Test
    void mask_shouldMaskEmailAddress() {
        String result = piiMaskingService.mask(
                "Contact me at test@example.com");

        assertFalse(result.contains("test@example.com"));
        assertTrue(result.contains("[MASKED]"));
    }

    @Test
    void mask_shouldMaskPanNumber() {
        String result = piiMaskingService.mask(
                "My PAN is ABCDE1234F");

        assertFalse(result.contains("ABCDE1234F"));
        assertTrue(result.contains("[MASKED]"));
    }

    @Test
    void mask_shouldMaskAadhaarNumber() {
        String result = piiMaskingService.mask(
                "My Aadhaar number is 1234 5678 9012");

        assertFalse(result.contains("1234 5678 9012"));
        assertTrue(result.contains("[MASKED]"));
    }

    @Test
    void mask_shouldMaskCardNumber() {
        String result = piiMaskingService.mask(
                "My card number is 4111111111111111");

        assertFalse(result.contains("4111111111111111"));
        assertTrue(result.contains("[MASKED]"));
    }

    @Test
    void mask_shouldMaskIndianPhoneNumber() {
        String result = piiMaskingService.mask(
                "Call me at 9876543210");

        assertFalse(result.contains("9876543210"));
        assertTrue(result.contains("[MASKED]"));
    }

    @Test
    void mask_shouldMaskAccountNumber() {
        String result = piiMaskingService.mask(
                "My account number is 123456789012");

        assertFalse(result.contains("123456789012"));
        assertTrue(result.contains("[MASKED]"));
    }

    @Test
    void mask_shouldMaskJwtToken() {
        String token =
                "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxMjMifQ.signature";

        String result = piiMaskingService.mask(
                "Token: " + token);

        assertFalse(result.contains(token));
        assertTrue(result.contains("[MASKED]"));
    }

    @Test
    void mask_shouldMaskExplicitOtp() {
        String result = piiMaskingService.mask("Your OTP is 123456");

        assertFalse(result.contains("123456"));
        assertTrue(result.contains("OTP is [MASKED]"));
    }

    @Test
    void mask_shouldPreserveOrdinaryText() {
        String input = "How can I check my transaction status?";

        assertEquals(input, piiMaskingService.mask(input));
    }

    @Test
    void mask_shouldMaskMultipleSensitiveValues() {
        String result = piiMaskingService.mask(
                "Email test@example.com and phone 9876543210");

        assertFalse(result.contains("test@example.com"));
        assertFalse(result.contains("9876543210"));
        assertTrue(result.contains("[MASKED]"));
    }
}
