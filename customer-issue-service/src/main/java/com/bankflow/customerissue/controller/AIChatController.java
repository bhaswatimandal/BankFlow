
package com.bankflow.customerissue.controller;

import java.util.UUID;

import com.bankflow.customerissue.ai.AIChatService;
import com.bankflow.customerissue.dto.AIChatRequest;
import com.bankflow.customerissue.dto.AIChatResponse;
import com.bankflow.customerissue.utils.CustomerIssueConstants;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(CustomerIssueConstants.CUSTOMER_ASSISTANT_API_PATH)
public class AIChatController {

    private final AIChatService aiChatService;

    public AIChatController(AIChatService aiChatService) {
        this.aiChatService = aiChatService;
    }

    @PostMapping(CustomerIssueConstants.CUSTOMER_ASSISTANT_CHAT_PATH)
    public ResponseEntity<AIChatResponse> chat(
            @Valid @RequestBody AIChatRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        if (jwt == null) {
        	return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        String customerIdClaim = jwt.getClaimAsString(
                CustomerIssueConstants.JWT_CUSTOMER_ID_CLAIM);

        if (customerIdClaim == null || customerIdClaim.isBlank()) {
            return ResponseEntity.status(401).build();
        }

        UUID authenticatedCustomerId;

        try {
            authenticatedCustomerId = UUID.fromString(customerIdClaim);
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.status(401).build();
        }

        String response = aiChatService.generateResponse(
                request.getMessage(),
                authenticatedCustomerId);

        return ResponseEntity.ok(new AIChatResponse(response));
    }
}
