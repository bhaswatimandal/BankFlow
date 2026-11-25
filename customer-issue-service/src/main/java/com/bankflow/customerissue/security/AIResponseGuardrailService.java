package com.bankflow.customerissue.security;

import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

@Service
public class AIResponseGuardrailService {

    private static final String SAFE_FALLBACK_MESSAGE =
            "I’m sorry, but I couldn't safely generate a response. "
            + "Please contact official BankFlow support for assistance.";

    /*
     * Detects credentials when they are explicitly exposed
     * with their associated labels.
     */
    private static final Pattern CREDENTIAL_PATTERN = Pattern.compile(
            "(?i)\\b(password|passcode|pin|cvv|cvc|otp|"
                    + "one[- ]time password|verification code)"
                    + "\\s*(?:is|:|=)\\s*\\S+"
    );

    /*
     * Detects common bearer tokens.
     */
    private static final Pattern BEARER_TOKEN_PATTERN = Pattern.compile(
            "(?i)\\bBearer\\s+\\S+"
    );

    private final PiiDetectionService piiDetectionService;
    private final PiiMaskingService piiMaskingService;

    public AIResponseGuardrailService(
            PiiDetectionService piiDetectionService,
            PiiMaskingService piiMaskingService) {

        this.piiDetectionService = piiDetectionService;
        this.piiMaskingService = piiMaskingService;
    }

    /**
     * Validates and sanitizes an AI-generated response.
     *
     * @param response original AI response
     * @return sanitized response or safe fallback
     */
    public String validateAndSanitize(String response) {

        if (response == null || response.isBlank()) {
            return SAFE_FALLBACK_MESSAGE;
        }

        // Reject responses that expose credentials or authentication secrets.
        if (containsSensitiveCredentials(response)) {
            return SAFE_FALLBACK_MESSAGE;
        }

        // Mask detectable personal and banking information.
        if (piiDetectionService.containsPii(response)) {
            return piiMaskingService.mask(response);
        }

        return response;
    }

    private boolean containsSensitiveCredentials(String response) {

        return CREDENTIAL_PATTERN.matcher(response).find()
                || BEARER_TOKEN_PATTERN.matcher(response).find();
    }
}