package com.bankflow.auth.service;
import com.bankflow.auth.dto.AdminCustomerResponse;
import com.bankflow.auth.dto.AuthResponse;
import com.bankflow.auth.dto.AuthResult;
import com.bankflow.auth.dto.CustomerLookupResponse;
import com.bankflow.auth.dto.LoginRequest;
import com.bankflow.auth.dto.RefreshTokenRotation;
import com.bankflow.auth.dto.RegisterRequest;
import com.bankflow.auth.dto.RegisterResponse;
import com.bankflow.auth.entity.AuthUser;
import com.bankflow.auth.exception.AccountInactiveException;
import com.bankflow.auth.exception.EmailAlreadyRegisteredException;
import com.bankflow.auth.exception.InvalidCredentialsException;
import com.bankflow.auth.repository.AuthUserRepository;
import com.bankflow.auth.utils.AuthConstants;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger logger =
            LoggerFactory.getLogger(AuthServiceImpl.class);

    private final AuthUserRepository authUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public AuthServiceImpl(
            AuthUserRepository authUserRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RefreshTokenService refreshTokenService) {

        this.authUserRepository = authUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }
    @Override
    @Transactional
    public RegisterResponse register(RegisterRequest request) {

        String normalizedEmail =
                request.getEmail().trim().toLowerCase(Locale.ROOT);

        if (authUserRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new EmailAlreadyRegisteredException(
                    AuthConstants.USER_ALREADY_EXISTS_MESSAGE
            );
        }
        UUID customerId = UUID.randomUUID();

        String passwordHash =
                passwordEncoder.encode(request.getPassword());

        AuthUser authUser = new AuthUser(
                customerId,
                normalizedEmail,
                passwordHash,
                AuthConstants.DEFAULT_CUSTOMER_ROLE,
                AuthConstants.DEFAULT_USER_STATUS
        );

        AuthUser savedUser = authUserRepository.save(authUser);

        logger.info(
                "Registration successful. userId={}, customerId={}",
                savedUser.getUserId(),
                savedUser.getCustomerId()
        );

        return new RegisterResponse(
                savedUser.getUserId(),
                savedUser.getCustomerId(),
                savedUser.getEmail(),
                AuthConstants.REGISTRATION_SUCCESS_MESSAGE
        );
    }
    
    @Override
    @Transactional
    public AuthResult login(LoginRequest request) {

        try {
            String normalizedEmail = request.getEmail()
                    .trim()
                    .toLowerCase(Locale.ROOT);

            AuthUser user = authUserRepository
                    .findByEmailIgnoreCase(normalizedEmail)
                    .orElseThrow(() ->
                            new InvalidCredentialsException(
                                    AuthConstants.INVALID_CREDENTIALS_MESSAGE));

            if (!passwordEncoder.matches(
                    request.getPassword(),
                    user.getPasswordHash())) {

                throw new InvalidCredentialsException(
                        AuthConstants.INVALID_CREDENTIALS_MESSAGE);
            }

            if (!AuthConstants.DEFAULT_USER_STATUS.equals(user.getStatus())) {
                throw new AccountInactiveException(
                        "Your account is not active");
            }

            String accessToken = jwtService.generateToken(user);

            String refreshToken =
                    refreshTokenService.createRefreshToken(user);

            AuthResponse authResponse = new AuthResponse(
                    accessToken,
                    "Bearer",
                    user.getCustomerId(),
                    user.getRole()
            );

            logger.info(
                    "Login successful. userId={}, role={}",
                    user.getUserId(),
                    user.getRole()
            );

            return new AuthResult(authResponse, refreshToken);

        } catch (RuntimeException exception) {
            logger.error("Login failed", exception);
            throw exception;
        }
    }
    
    @Override
    @Transactional(readOnly = true)
    public long getTotalCustomerCount() {
        try {
            long customerCount = authUserRepository.countByRole(
                    AuthConstants.DEFAULT_CUSTOMER_ROLE
            );

            logger.info("Total customer count retrieved successfully: {}",
                    customerCount);

            return customerCount;

        } catch (RuntimeException exception) {
            logger.error("Failed to retrieve total customer count", exception);
            throw exception;
        }
    }
    
    @Override
    @Transactional(readOnly = true)
    public CustomerLookupResponse getCustomerById(UUID customerId) {

        try {
            if (customerId == null) {
                throw new IllegalArgumentException(
                        "Customer ID cannot be null");
            }

            AuthUser user = authUserRepository
                    .findByCustomerId(customerId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Customer not found"));

            String customerName = user.getEmail()
                    .substring(0, user.getEmail().indexOf("@"))
                    .replace(".", " ")
                    .replace("_", " ")
                    .replace("-", " ");

            customerName = java.util.Arrays.stream(
                    customerName.trim().split("\\s+"))
                    .filter(part -> !part.isBlank())
                    .map(part -> part.substring(0, 1).toUpperCase()
                            + part.substring(1).toLowerCase())
                    .collect(java.util.stream.Collectors.joining(" "));

            return new CustomerLookupResponse(
                    user.getCustomerId(),
                    customerName);

        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (Exception exception) {
            logger.error("Failed to retrieve customer details");
            throw exception;
        }
    }
   
    
    @Override
    @Transactional(readOnly = true)
    public List<AdminCustomerResponse> getAllCustomers() {
        try {
            logger.info("Fetching all registered customers for ADMIN");

            return authUserRepository
                    .findAllByRole(AuthConstants.DEFAULT_CUSTOMER_ROLE)
                    .stream()
                    .map(user -> new AdminCustomerResponse(
                            user.getCustomerId(),
                            user.getEmail(),
                            user.getStatus(),
                            user.getCreatedAt()
                    ))
                    .toList();

        } catch (RuntimeException exception) {
            logger.error("Failed to retrieve all customers", exception);
            throw exception;
        }
    }
    
    @Override
    @Transactional
    public AuthResult refresh(String rawRefreshToken) {

        try {
            RefreshTokenRotation rotation =
                    refreshTokenService.rotateRefreshToken(rawRefreshToken);

            AuthUser user = rotation.user();

            if (!AuthConstants.DEFAULT_USER_STATUS.equals(user.getStatus())) {
                throw new AccountInactiveException(
                        "Your account is not active");
            }

            String accessToken = jwtService.generateToken(user);

            AuthResponse response = new AuthResponse(
                    accessToken,
                    "Bearer",
                    user.getCustomerId(),
                    user.getRole()
            );

            logger.info(
                    "Access token refreshed successfully. userId={}",
                    user.getUserId()
            );

            return new AuthResult(response, rotation.refreshToken());

        } catch (RuntimeException exception) {
            logger.error("Token refresh failed", exception);
            throw exception;
        }
    }
}