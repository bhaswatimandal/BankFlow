package com.bankflow.customerissue.security;

import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

@Service
public class PiiMaskingService {

    private static final String MASKED_VALUE = "[MASKED]";

    private static final Pattern JWT_PATTERN = Pattern.compile(
            "\\beyJ[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\b"
    );

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b"
    );

    private static final Pattern PAN_PATTERN = Pattern.compile(
            "\\b[A-Z]{5}[0-9]{4}[A-Z]\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern AADHAAR_PATTERN = Pattern.compile(
            "(?<!\\d)(?:\\d{4}[ -]?){2}\\d{4}(?!\\d)"
    );

    private static final Pattern CARD_PATTERN = Pattern.compile(
            "(?<!\\d)(?:\\d[ -]?){13,18}\\d(?!\\d)"
    );

    private static final Pattern PHONE_PATTERN = Pattern.compile(
            "(?<!\\d)(?:\\+91[ -]?)?[6-9]\\d{9}(?!\\d)"
    );

    private static final Pattern ACCOUNT_PATTERN = Pattern.compile(
            "(?<!\\d)\\d{9,18}(?!\\d)"
    );

    private static final Pattern OTP_PATTERN = Pattern.compile(
            "(?i)(\\b(?:otp|one[- ]time password|verification code)"
                    + "\\s*(?:is|:|=)?\\s*)\\d{4,8}\\b"
    );

    /**
     * Masks sensitive information before sending data to an AI model.
     *
     * @param input original text
     * @return text with sensitive information masked
     */
    public String mask(String input) {

        if (input == null || input.isBlank()) {
            return input;
        }

        String masked = input;

        // Authentication secrets
        masked = JWT_PATTERN.matcher(masked).replaceAll(MASKED_VALUE);

        // Personal identification information
        masked = EMAIL_PATTERN.matcher(masked).replaceAll(MASKED_VALUE);
        masked = PAN_PATTERN.matcher(masked).replaceAll(MASKED_VALUE);
        masked = AADHAAR_PATTERN.matcher(masked).replaceAll(MASKED_VALUE);

        // Banking information
        masked = CARD_PATTERN.matcher(masked).replaceAll(MASKED_VALUE);
        masked = PHONE_PATTERN.matcher(masked).replaceAll(MASKED_VALUE);
        masked = ACCOUNT_PATTERN.matcher(masked).replaceAll(MASKED_VALUE);

        // OTPs are masked only when explicitly identified as such.
        masked = OTP_PATTERN.matcher(masked).replaceAll("$1" + MASKED_VALUE);

        return masked;
    }
}