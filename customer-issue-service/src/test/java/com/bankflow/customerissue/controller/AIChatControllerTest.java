
package com.bankflow.customerissue.controller;

import com.bankflow.customerissue.ai.AIChatService;
import com.bankflow.customerissue.exception.AIServiceException;
import com.bankflow.customerissue.exception.GlobalExceptionHandler;
import com.bankflow.customerissue.utils.CustomerIssueConstants;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AIChatControllerTest {

    private static final String CHAT_URL =
            "/api/v1/customer-assistant/chat";

    private MockMvc mockMvc;

    private AIChatService aiChatService;

    private UUID customerId;

    @BeforeEach
    void setUp() {

        aiChatService = mock(AIChatService.class);

        customerId = UUID.randomUUID();

        AIChatController controller =
                new AIChatController(aiChatService);

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setCustomArgumentResolvers(
                        new AuthenticationPrincipalArgumentResolver())
                .setControllerAdvice(
                        new GlobalExceptionHandler())
                .build();

        authenticateCustomer(customerId);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateCustomer(UUID id) {

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .claim(
                        CustomerIssueConstants.JWT_CUSTOMER_ID_CLAIM,
                        id.toString())
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();

        JwtAuthenticationToken authentication =
                new JwtAuthenticationToken(jwt, List.of());

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);
    }

    // ---------------------------------------------------------
    // VALID MESSAGE
    // ---------------------------------------------------------

    @Test
    void chat_whenMessageIsValid_shouldReturnAIResponse()
            throws Exception {

        String message =
                "How can I check my transaction status?";

        String expectedResponse =
                "Check your transaction history.";

        when(aiChatService.generateResponse(
                message,
                customerId))
                .thenReturn(expectedResponse);

        mockMvc.perform(
                        post(CHAT_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "message": "How can I check my transaction status?"
                                        }
                                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response")
                        .value(expectedResponse));

        verify(aiChatService)
                .generateResponse(message, customerId);
    }

    // ---------------------------------------------------------
    // BLANK MESSAGE
    // ---------------------------------------------------------

    @Test
    void chat_whenMessageIsBlank_shouldReturnBadRequest()
            throws Exception {

        mockMvc.perform(
                        post(CHAT_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "message": " "
                                        }
                                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(aiChatService);
    }

    // ---------------------------------------------------------
    // MESSAGE EXCEEDS MAXIMUM LENGTH
    // ---------------------------------------------------------

    @Test
    void chat_whenMessageExceedsMaximumLength_shouldReturnBadRequest()
            throws Exception {

        String longMessage = "a".repeat(2001);

        String requestBody = """
                {
                    "message": "%s"
                }
                """.formatted(longMessage);

        mockMvc.perform(
                        post(CHAT_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(aiChatService);
    }

    // ---------------------------------------------------------
    // AI SERVICE FAILURE
    // ---------------------------------------------------------

    @Test
    void chat_whenAIServiceFails_shouldReturnServiceUnavailable()
            throws Exception {

        String message = "Check my transaction";

        when(aiChatService.generateResponse(
                message,
                customerId))
                .thenThrow(
                        new AIServiceException(
                                "Unable to generate an AI response at this time",
                                new RuntimeException(
                                        "Simulated AI failure")));

        mockMvc.perform(
                        post(CHAT_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "message": "Check my transaction"
                                        }
                                        """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message")
                        .value(
                                "The AI assistant is temporarily unavailable. Please try again later."));

        verify(aiChatService)
                .generateResponse(message, customerId);
    }

    // ---------------------------------------------------------
    // JWT MISSING
    // ---------------------------------------------------------

    @Test
    void chat_whenJwtIsMissing_shouldReturnUnauthorized()
            throws Exception {

        SecurityContextHolder.clearContext();

        mockMvc.perform(
                        post(CHAT_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "message": "Check my transaction"
                                        }
                                        """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(aiChatService);
    }

    // ---------------------------------------------------------
    // CUSTOMER ID CLAIM MISSING
    // ---------------------------------------------------------

    @Test
    void chat_whenCustomerIdClaimIsMissing_shouldReturnUnauthorized()
            throws Exception {

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();

        JwtAuthenticationToken authentication =
                new JwtAuthenticationToken(jwt, List.of());

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        mockMvc.perform(
                        post(CHAT_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "message": "Check my transaction"
                                        }
                                        """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(aiChatService);
    }

    // ---------------------------------------------------------
    // CUSTOMER ID CLAIM BLANK
    // ---------------------------------------------------------

    @Test
    void chat_whenCustomerIdClaimIsBlank_shouldReturnUnauthorized()
            throws Exception {

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .claim(
                        CustomerIssueConstants.JWT_CUSTOMER_ID_CLAIM,
                        " ")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();

        JwtAuthenticationToken authentication =
                new JwtAuthenticationToken(jwt, List.of());

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        mockMvc.perform(
                        post(CHAT_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "message": "Check my transaction"
                                        }
                                        """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(aiChatService);
    }

    // ---------------------------------------------------------
    // INVALID CUSTOMER ID CLAIM
    // ---------------------------------------------------------

    @Test
    void chat_whenCustomerIdClaimIsInvalid_shouldReturnUnauthorized()
            throws Exception {

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .claim(
                        CustomerIssueConstants.JWT_CUSTOMER_ID_CLAIM,
                        "invalid-uuid")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();

        JwtAuthenticationToken authentication =
                new JwtAuthenticationToken(jwt, List.of());

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        mockMvc.perform(
                        post(CHAT_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "message": "Check my transaction"
                                        }
                                        """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(aiChatService);
    }

    // ---------------------------------------------------------
    // MALFORMED JSON
    // ---------------------------------------------------------

    @Test
    void chat_whenRequestBodyIsInvalid_shouldReturnBadRequest()
            throws Exception {

        mockMvc.perform(
                        post(CHAT_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(aiChatService);
    }
}
