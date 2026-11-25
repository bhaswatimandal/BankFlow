
package com.bankflow.notification.config;

import com.bankflow.notification.controller.NotificationController;
import com.bankflow.notification.security.CustomerAuthorizationService;
import com.bankflow.notification.service.NotificationService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NotificationController.class)
@Import(SecurityConfig.class)
@AutoConfigureMockMvc
@EnableWebSecurity
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NotificationService notificationService;

    @MockitoBean
    private CustomerAuthorizationService authorizationService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void shouldRequireAuthenticationForNotificationEndpoint()
            throws Exception {

        mockMvc.perform(
                get("/api/v1/notifications")
                        .param("customerId",
                                "11111111-1111-1111-1111-111111111111"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRequireAuthenticationForUnreadEndpoint()
            throws Exception {

        mockMvc.perform(
                get("/api/v1/notifications/unread")
                        .param("customerId",
                                "11111111-1111-1111-1111-111111111111"))
                .andExpect(status().isUnauthorized());
    }
}
