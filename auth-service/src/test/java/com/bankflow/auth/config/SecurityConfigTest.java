
package com.bankflow.auth.config;

import com.bankflow.auth.controller.AuthController;
import com.bankflow.auth.dto.AuthResponse;
import com.bankflow.auth.dto.RegisterResponse;
import com.bankflow.auth.service.AuthService;
import com.bankflow.auth.utils.AuthConstants;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
@AutoConfigureMockMvc
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void shouldAllowPublicRegistrationEndpoint() throws Exception {

        UUID userId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        when(authService.register(any()))
                .thenReturn(new RegisterResponse(
                        userId,
                        customerId,
                        "customer@gmail.com",
                        AuthConstants.REGISTRATION_SUCCESS_MESSAGE
                ));

        mockMvc.perform(post(
                        AuthConstants.AUTH_API_BASE_PATH
                                + AuthConstants.REGISTER_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email": "customer@gmail.com",
                          "password": "StrongPassword123"
                        }
                        """))
                .andExpect(status().isCreated());
    }

    @Test
    void shouldAllowPublicLoginEndpoint() throws Exception {

        UUID customerId = UUID.randomUUID();
        
        when(authService.login(any()))
                .thenReturn(new AuthResponse(
                        "test-token",
                        "Bearer",
                        customerId,null 
                ));

        mockMvc.perform(post(
                        AuthConstants.AUTH_API_BASE_PATH
                                + AuthConstants.LOGIN_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email": "customer@gmail.com",
                          "password": "StrongPassword123"
                        }
                        """))
                .andExpect(status().isOk());
    }

    @Test
    void shouldRejectUnauthenticatedProtectedEndpoint()
            throws Exception {

        mockMvc.perform(get("/api/v1/accounts"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldNotCreateHttpSession() throws Exception {

        mockMvc.perform(post(
                        AuthConstants.AUTH_API_BASE_PATH
                                + AuthConstants.LOGIN_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email": "customer@gmail.com",
                          "password": "StrongPassword123"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist("Set-Cookie"));
    }
}
