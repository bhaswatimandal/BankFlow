package com.bankflow.fraud.controller;

import com.bankflow.fraud.dto.FraudEvaluationRequest;
import com.bankflow.fraud.dto.FraudEvaluationResponse;
import com.bankflow.fraud.service.FraudEvaluationService;
import com.bankflow.fraud.utils.FraudConstants;

import org.springframework.data.domain.Sort;
import jakarta.validation.Valid;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping(FraudConstants.FRAUD_API_PATH)
public class FraudController {

    private final FraudEvaluationService fraudEvaluationService;
    private static final Logger log =
            LoggerFactory.getLogger(FraudController.class);

    public FraudController(
            FraudEvaluationService fraudEvaluationService) {

        this.fraudEvaluationService = fraudEvaluationService;
    }

    @PostMapping(FraudConstants.EVALUATE_ENDPOINT)
    public ResponseEntity<FraudEvaluationResponse> evaluateTransaction(
            @Valid @RequestBody FraudEvaluationRequest request) {

        FraudEvaluationResponse response =
                fraudEvaluationService.evaluate(request);

        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/transaction/{transactionId}")
    public ResponseEntity<FraudEvaluationResponse> getEvaluationByTransactionId(
            @PathVariable UUID transactionId) {

        return fraudEvaluationService
                .getEvaluationByTransactionId(transactionId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
    


    @GetMapping("/alerts")
    public ResponseEntity<Page<FraudEvaluationResponse>> getAlerts(
            @RequestParam(required = false) String decision,
            @PageableDefault(
                    size = 10,
                    sort = "evaluatedAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)
                || !authentication.isAuthenticated()) {
            throw new AccessDeniedException(
                    "Authenticated user context is unavailable");
        }

        String role = jwtAuthentication.getToken()
                .getClaimAsString("role");

        if (role == null || role.isBlank()) {
            throw new AccessDeniedException(
                    "User role is missing from authentication token");
        }

        Page<FraudEvaluationResponse> alerts;

        if ("CUSTOMER".equalsIgnoreCase(role)) {

            String customerIdClaim = jwtAuthentication.getToken()
                    .getClaimAsString("customerId");

            if (customerIdClaim == null || customerIdClaim.isBlank()) {
                throw new AccessDeniedException(
                        "Customer ID is missing from authentication token");
            }

            UUID customerId = UUID.fromString(customerIdClaim);

            alerts = fraudEvaluationService.getAlerts(
                    customerId, decision, pageable);

        } else if ("ADMIN".equalsIgnoreCase(role)
                || "OPERATOR".equalsIgnoreCase(role)) {

            alerts = fraudEvaluationService.getAlerts(
                    null, decision, pageable);

        } else {
            throw new AccessDeniedException(
                    "You are not authorized to access fraud alerts");
        }

        return ResponseEntity.ok(alerts);
    }

}