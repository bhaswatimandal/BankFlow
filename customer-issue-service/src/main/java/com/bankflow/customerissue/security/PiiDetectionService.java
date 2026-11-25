package com.bankflow.customerissue.security;

import org.springframework.stereotype.Service;

@Service
public class PiiDetectionService {

    private final PiiMaskingService piiMaskingService;

    public PiiDetectionService(PiiMaskingService piiMaskingService) {
        this.piiMaskingService = piiMaskingService;
    }

    /**
     * Checks whether the input contains detectable sensitive information.
     *
     * @param input text to inspect
     * @return true if sensitive information is detected
     */
    public boolean containsPii(String input) {

        if (input == null || input.isBlank()) {
            return false;
        }

        return !input.equals(piiMaskingService.mask(input));
    }
}