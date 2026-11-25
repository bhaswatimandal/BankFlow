
package com.bankflow.account.filter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class InternalServiceKeyFilter extends OncePerRequestFilter {

    private static final String INTERNAL_PATH = "/api/v1/accounts/internal/";
    private static final String SERVICE_KEY_HEADER = "X-Internal-Service-Key";

    private final String expectedServiceKey;

    public InternalServiceKeyFilter(String expectedServiceKey) {
        if (expectedServiceKey == null || expectedServiceKey.isBlank()) {
            throw new IllegalArgumentException(
                    "Internal service key must be configured");
        }
        this.expectedServiceKey = expectedServiceKey;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(INTERNAL_PATH);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String providedKey = request.getHeader(SERVICE_KEY_HEADER);

        if (providedKey == null || !MessageDigest.isEqual(
                expectedServiceKey.getBytes(StandardCharsets.UTF_8),
                providedKey.getBytes(StandardCharsets.UTF_8))) {

            response.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Invalid internal service credentials");
            return;
        }

        filterChain.doFilter(request, response);
    }
}
