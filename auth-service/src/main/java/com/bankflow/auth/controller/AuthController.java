package com.bankflow.auth.controller;

import com.bankflow.auth.dto.AdminCustomerResponse;
import com.bankflow.auth.dto.AuthResponse;
import com.bankflow.auth.dto.AuthResult;
import com.bankflow.auth.dto.CustomerLookupResponse;
import com.bankflow.auth.dto.LoginRequest;
import com.bankflow.auth.dto.RegisterRequest;
import com.bankflow.auth.dto.RegisterResponse;
import com.bankflow.auth.exception.InvalidRefreshTokenException;
import com.bankflow.auth.service.AuthService;
import com.bankflow.auth.service.RefreshTokenService;
import com.bankflow.auth.utils.AuthConstants;
import jakarta.validation.Valid;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.ResponseCookie;
@RestController
@RequestMapping(AuthConstants.AUTH_API_BASE_PATH)
public class AuthController {

    private static final Logger logger =
            LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;
    private final RefreshTokenService refreshTokenService;
    
    public AuthController(
            AuthService authService,
            RefreshTokenService refreshTokenService) {
        this.authService = authService;
        this.refreshTokenService = refreshTokenService;
    }
    
    @Value("${bankflow.refresh-token.cookie-secure:false}")
    private boolean cookieSecure;

    @Value("${bankflow.refresh-token.expiration-ms}")
    private long refreshTokenExpirationMs;
    
    @Value("${bankflow.security.allowed-origin}")
    private String allowedOrigin;
    /**
     * Registers a new user.
     *
     * @param request registration details
     * @return registration response with HTTP 201
     */
    @PostMapping(AuthConstants.REGISTER_PATH)
    public ResponseEntity<RegisterResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        try {
            logger.info("Received user registration request");

            RegisterResponse response = authService.register(request);

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(response);

        } catch (RuntimeException exception) {
            logger.error("User registration request failed");
            throw exception;
        }
    }

    /**
     * Authenticates an existing user and returns a JWT.
     *
     * @param request login credentials
     * @return authentication response with HTTP 200
     */
    @PostMapping(AuthConstants.LOGIN_PATH)
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {

        try {
            logger.info("Received user login request");

            AuthResult result = authService.login(request);

            ResponseCookie refreshCookie = ResponseCookie
                    .from(
                            AuthConstants.REFRESH_TOKEN_COOKIE_NAME,
                            result.refreshToken()
                    )
                    .httpOnly(true)
                    .secure(cookieSecure)
                    .sameSite("Lax")
                    .path(AuthConstants.AUTH_API_BASE_PATH)
                    .maxAge(Duration.ofMillis(refreshTokenExpirationMs))
                    .build();

            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                    .body(result.authResponse());

        } catch (RuntimeException exception) {
            logger.error("User login request failed", exception);
            throw exception;
        }
    }
    
    /**
     * Retrieves the total number of registered customers.
     *
     * Only administrators can access this endpoint.
     */
    @GetMapping(AuthConstants.ADMIN_CUSTOMER_COUNT_PATH)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Long> getTotalCustomerCount() {

        try {
            logger.info("Received admin customer count request");

            long customerCount = authService.getTotalCustomerCount();

            return ResponseEntity.ok(customerCount);

        } catch (RuntimeException exception) {
            logger.error("Failed to retrieve admin customer count", exception);
            throw exception;
        }
    }
    
    @GetMapping(AuthConstants.CUSTOMER_ID_PATH)
    public ResponseEntity<CustomerLookupResponse> getCustomerById(
            @PathVariable("customerId") UUID customerId) {

        try {
            logger.info("Received customer lookup request");

            CustomerLookupResponse response =
                    authService.getCustomerById(customerId);

            return ResponseEntity.ok(response);

        } catch (RuntimeException exception) {
            logger.error("Customer lookup request failed");
            throw exception;
        }
    }
    
    @GetMapping(AuthConstants.ADMIN_CUSTOMERS_PATH)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AdminCustomerResponse>> getAllCustomers() {
        try {
            logger.info("Received admin request to fetch all customers");

            List<AdminCustomerResponse> customers =
                    authService.getAllCustomers();

            return ResponseEntity.ok(customers);

        } catch (RuntimeException exception) {
            logger.error("Failed to retrieve all customers", exception);
            throw exception;
        }
    }
    @PostMapping(AuthConstants.REFRESH_PATH)
    public ResponseEntity<AuthResponse> refresh(
            @CookieValue(
                    name = AuthConstants.REFRESH_TOKEN_COOKIE_NAME,
                    required = false
            ) String refreshToken,
            @RequestHeader("Origin") String origin) {

        try {
            if (!allowedOrigin.equals(origin)) {
                throw new InvalidRefreshTokenException(
                        "Invalid refresh request origin"
                );
            }

            AuthResult result = authService.refresh(refreshToken);

            ResponseCookie refreshCookie = ResponseCookie
                    .from(
                            AuthConstants.REFRESH_TOKEN_COOKIE_NAME,
                            result.refreshToken()
                    )
                    .httpOnly(true)
                    .secure(cookieSecure)
                    .sameSite("Lax")
                    .path(AuthConstants.AUTH_API_BASE_PATH)
                    .maxAge(Duration.ofMillis(refreshTokenExpirationMs))
                    .build();

            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                    .body(result.authResponse());

        } catch (RuntimeException exception) {
            logger.error("Token refresh request failed", exception);
            throw exception;
        }
    }
    
    @PostMapping(AuthConstants.LOGOUT_PATH)
    public ResponseEntity<Void> logout(
            @CookieValue(
                    name = AuthConstants.REFRESH_TOKEN_COOKIE_NAME,
                    required = false
            ) String refreshToken,
            @RequestHeader("Origin") String origin) {

        try {
            if (!allowedOrigin.equals(origin)) {
                throw new InvalidRefreshTokenException(
                        "Invalid logout request origin"
                );
            }

            refreshTokenService.revokeSession(refreshToken);

            ResponseCookie clearCookie = ResponseCookie
                    .from(AuthConstants.REFRESH_TOKEN_COOKIE_NAME, "")
                    .httpOnly(true)
                    .secure(cookieSecure)
                    .sameSite("Lax")
                    .path(AuthConstants.AUTH_API_BASE_PATH)
                    .maxAge(Duration.ZERO)
                    .build();

            return ResponseEntity.noContent()
                    .header(HttpHeaders.SET_COOKIE, clearCookie.toString())
                    .build();

        } catch (RuntimeException exception) {
            logger.error("Logout request failed", exception);
            throw exception;
        }
    }
}
