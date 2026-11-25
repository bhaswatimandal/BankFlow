
package com.bankflow.auth.service;

import com.bankflow.auth.dto.AuthResponse;
import com.bankflow.auth.dto.AuthResult;
import com.bankflow.auth.dto.LoginRequest;
import com.bankflow.auth.dto.RegisterRequest;
import com.bankflow.auth.dto.RegisterResponse;
import com.bankflow.auth.entity.AuthUser;
import com.bankflow.auth.exception.AccountInactiveException;
import com.bankflow.auth.exception.EmailAlreadyRegisteredException;
import com.bankflow.auth.exception.InvalidCredentialsException;
import com.bankflow.auth.repository.AuthUserRepository;
import com.bankflow.auth.utils.AuthConstants;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private AuthUserRepository authUserRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthServiceImpl authService;

    private UUID userId;
    private UUID customerId;

    private AuthUser activeUser;

    @BeforeEach
    void setUp() {

        userId = UUID.randomUUID();
        customerId = UUID.randomUUID();

        activeUser = new AuthUser(
                customerId,
                "customer@gmail.com",
                "encoded-password",
                AuthConstants.DEFAULT_CUSTOMER_ROLE,
                AuthConstants.DEFAULT_USER_STATUS
        );
    }

    // ---------------- REGISTER TESTS ----------------

    @Test
    void shouldRegisterUserSuccessfully() {

        RegisterRequest request = new RegisterRequest();
        request.setEmail(" Customer@Gmail.com ");
        request.setPassword("StrongPassword123");

        when(authUserRepository.existsByEmailIgnoreCase(
                "customer@gmail.com")).thenReturn(false);

        when(passwordEncoder.encode("StrongPassword123"))
                .thenReturn("encoded-password");

        AuthUser savedUser = mock(AuthUser.class);

        when(savedUser.getUserId()).thenReturn(userId);
        when(savedUser.getCustomerId()).thenReturn(customerId);
        when(savedUser.getEmail()).thenReturn("customer@gmail.com");

        when(authUserRepository.save(any(AuthUser.class)))
                .thenReturn(savedUser);

        RegisterResponse response = authService.register(request);

        assertNotNull(response);
        assertEquals(userId, response.getUserId());
        assertEquals(customerId, response.getCustomerId());
        assertEquals("customer@gmail.com", response.getEmail());
        assertEquals(
                AuthConstants.REGISTRATION_SUCCESS_MESSAGE,
                response.getMessage()
        );

        ArgumentCaptor<AuthUser> captor =
                ArgumentCaptor.forClass(AuthUser.class);

        verify(authUserRepository).save(captor.capture());

        AuthUser capturedUser = captor.getValue();

        assertNotNull(capturedUser.getCustomerId());
        assertEquals("customer@gmail.com", capturedUser.getEmail());
        assertEquals("encoded-password", capturedUser.getPasswordHash());
        assertEquals(
                AuthConstants.DEFAULT_CUSTOMER_ROLE,
                capturedUser.getRole()
        );
        assertEquals(
                AuthConstants.DEFAULT_USER_STATUS,
                capturedUser.getStatus()
        );

        verify(passwordEncoder).encode("StrongPassword123");
    }

    @Test
    void shouldNormalizeEmailDuringRegistration() {

        RegisterRequest request = new RegisterRequest();
        request.setEmail("  CUSTOMER@GMAIL.COM  ");
        request.setPassword("StrongPassword123");

        when(authUserRepository.existsByEmailIgnoreCase(
                "customer@gmail.com")).thenReturn(false);

        when(passwordEncoder.encode(anyString()))
                .thenReturn("encoded-password");

        when(authUserRepository.save(any(AuthUser.class)))
                .thenReturn(mock(AuthUser.class));

        authService.register(request);

        ArgumentCaptor<AuthUser> captor =
                ArgumentCaptor.forClass(AuthUser.class);

        verify(authUserRepository).save(captor.capture());

        assertEquals(
                "customer@gmail.com",
                captor.getValue().getEmail()
        );
    }

    @Test
    void shouldThrowExceptionWhenEmailAlreadyRegistered() {

        RegisterRequest request = new RegisterRequest();
        request.setEmail("customer@gmail.com");
        request.setPassword("StrongPassword123");

        when(authUserRepository.existsByEmailIgnoreCase(
                "customer@gmail.com")).thenReturn(true);

        assertThrows(
                EmailAlreadyRegisteredException.class,
                () -> authService.register(request)
        );

        verify(authUserRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(anyString());
    }

    // ---------------- LOGIN TESTS ----------------

    @Test
    void shouldLoginSuccessfully() {

        LoginRequest request = new LoginRequest();
        request.setEmail("customer@gmail.com");
        request.setPassword("StrongPassword123");

        when(authUserRepository.findByEmailIgnoreCase(
                "customer@gmail.com"))
                .thenReturn(Optional.of(activeUser));

        when(passwordEncoder.matches(
                "StrongPassword123",
                "encoded-password"))
                .thenReturn(true);

        when(jwtService.generateToken(activeUser))
                .thenReturn("generated-jwt-token");

        AuthResult response = authService.login(request);

        assertNotNull(response);
        assertEquals("generated-jwt-token", response.getAccessToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals(customerId, response.getCustomerId());

        verify(jwtService).generateToken(activeUser);
    }

    @Test
    void shouldNormalizeEmailDuringLogin() {

        LoginRequest request = new LoginRequest();
        request.setEmail(" CUSTOMER@GMAIL.COM ");
        request.setPassword("StrongPassword123");

        when(authUserRepository.findByEmailIgnoreCase(
                "customer@gmail.com"))
                .thenReturn(Optional.of(activeUser));

        when(passwordEncoder.matches(anyString(), anyString()))
                .thenReturn(true);

        when(jwtService.generateToken(activeUser))
                .thenReturn("generated-jwt-token");

        authService.login(request);

        verify(authUserRepository)
                .findByEmailIgnoreCase("customer@gmail.com");
    }

    @Test
    void shouldThrowExceptionWhenUserDoesNotExist() {

        LoginRequest request = new LoginRequest();
        request.setEmail("unknown@gmail.com");
        request.setPassword("StrongPassword123");

        when(authUserRepository.findByEmailIgnoreCase(
                "unknown@gmail.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(request)
        );

        verify(passwordEncoder, never())
                .matches(anyString(), anyString());

        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void shouldThrowExceptionWhenPasswordIsIncorrect() {

        LoginRequest request = new LoginRequest();
        request.setEmail("customer@gmail.com");
        request.setPassword("WrongPassword123");

        when(authUserRepository.findByEmailIgnoreCase(
                "customer@gmail.com"))
                .thenReturn(Optional.of(activeUser));

        when(passwordEncoder.matches(
                "WrongPassword123",
                "encoded-password"))
                .thenReturn(false);

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(request)
        );

        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void shouldThrowExceptionWhenAccountIsInactive() {

        activeUser.setStatus("INACTIVE");

        LoginRequest request = new LoginRequest();
        request.setEmail("customer@gmail.com");
        request.setPassword("StrongPassword123");

        when(authUserRepository.findByEmailIgnoreCase(
                "customer@gmail.com"))
                .thenReturn(Optional.of(activeUser));

        when(passwordEncoder.matches(
                "StrongPassword123",
                "encoded-password"))
                .thenReturn(true);

        assertThrows(
                AccountInactiveException.class,
                () -> authService.login(request)
        );

        verify(jwtService, never()).generateToken(any());
    }
}
