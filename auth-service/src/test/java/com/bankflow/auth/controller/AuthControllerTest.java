
package com.bankflow.auth.controller;

import com.bankflow.auth.dto.AuthResponse;
import com.bankflow.auth.dto.LoginRequest;
import com.bankflow.auth.dto.RegisterRequest;
import com.bankflow.auth.dto.RegisterResponse;
import com.bankflow.auth.service.AuthService;
import com.bankflow.auth.utils.AuthConstants;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    private static final String REGISTER_URL =
            AuthConstants.AUTH_API_BASE_PATH
                    + AuthConstants.REGISTER_PATH;

    private static final String LOGIN_URL =
            AuthConstants.AUTH_API_BASE_PATH
                    + AuthConstants.LOGIN_PATH;

    @Test
    void shouldRegisterUserSuccessfully() throws Exception {

        UUID userId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        RegisterResponse response = new RegisterResponse(
                userId,
                customerId,
                "customer@gmail.com",
                AuthConstants.REGISTRATION_SUCCESS_MESSAGE
        );

        when(authService.register(any(RegisterRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post(REGISTER_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email": "customer@gmail.com",
                          "password": "StrongPassword123"
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId")
                        .value(userId.toString()))
                .andExpect(jsonPath("$.customerId")
                        .value(customerId.toString()))
                .andExpect(jsonPath("$.email")
                        .value("customer@gmail.com"))
                .andExpect(jsonPath("$.message")
                        .value(AuthConstants.REGISTRATION_SUCCESS_MESSAGE));

        verify(authService).register(any(RegisterRequest.class));
    }

    @Test
    void shouldLoginUserSuccessfully() throws Exception {

        UUID customerId = UUID.randomUUID();

        AuthResponse response = new AuthResponse(
                "generated-jwt-token",
                "Bearer",
                customerId,null
        );

        when(authService.login(any(LoginRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post(LOGIN_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email": "customer@gmail.com",
                          "password": "StrongPassword123"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken")
                        .value("generated-jwt-token"))
                .andExpect(jsonPath("$.tokenType")
                        .value("Bearer"))
                .andExpect(jsonPath("$.customerId")
                        .value(customerId.toString()));

        verify(authService).login(any(LoginRequest.class));
    }

    @Test
    void shouldRejectRegistrationWhenEmailIsInvalid() throws Exception {

        mockMvc.perform(post(REGISTER_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email": "invalid-email",
                          "password": "StrongPassword123"
                        }
                        """))
                .andExpect(status().isBadRequest());

        verify(authService, never()).register(any());
    }

    @Test
    void shouldRejectRegistrationWhenPasswordIsTooShort()
            throws Exception {

        mockMvc.perform(post(REGISTER_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email": "customer@gmail.com",
                          "password": "short"
                        }
                        """))
                .andExpect(status().isBadRequest());

        verify(authService, never()).register(any());
    }

    @Test
    void shouldRejectLoginWhenEmailIsMissing() throws Exception {

        mockMvc.perform(post(LOGIN_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "password": "StrongPassword123"
                        }
                        """))
                .andExpect(status().isBadRequest());

        verify(authService, never()).login(any());
    }

    @Test
    void shouldRejectLoginWhenPasswordIsMissing() throws Exception {

        mockMvc.perform(post(LOGIN_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email": "customer@gmail.com"
                        }
                        """))
                .andExpect(status().isBadRequest());

        verify(authService, never()).login(any());
    }
}
