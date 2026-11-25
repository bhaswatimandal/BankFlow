
package com.bankflow.fraud.service;

import com.bankflow.fraud.dto.FraudEvaluationRequest;
import com.bankflow.fraud.dto.FraudEvaluationResponse;
import com.bankflow.fraud.entity.FraudEvaluation;
import com.bankflow.fraud.enums.FraudDecision;
import com.bankflow.fraud.exception.FraudEvaluationException;
import com.bankflow.fraud.repository.FraudEvaluationRepository;
import com.bankflow.fraud.rule.FraudRuleEngine;
import com.bankflow.fraud.rule.FraudRuleEngineResult;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class FraudEvaluationServiceImplTest {

    private FraudRuleEngine fraudRuleEngine;
    private FraudEvaluationRepository fraudEvaluationRepository;
    private ObjectMapper objectMapper;
    private FraudEvaluationServiceImpl fraudEvaluationService;

    @BeforeEach
    void setUp() {
        fraudRuleEngine = mock(FraudRuleEngine.class);
        fraudEvaluationRepository = mock(FraudEvaluationRepository.class);
        objectMapper = new ObjectMapper();

        fraudEvaluationService = new FraudEvaluationServiceImpl(
                fraudRuleEngine,
                fraudEvaluationRepository,
                objectMapper,null
        );
    }

    @Test
    void shouldSaveAndReturnSuccessfulFraudEvaluation() throws Exception {
        FraudEvaluationRequest request = createRequest();

        List<String> rules = List.of("HIGH_TRANSACTION_VELOCITY");

        FraudRuleEngineResult engineResult =
                new FraudRuleEngineResult(
                        FraudDecision.REVIEW,
                        40,
                        rules
                );

        when(fraudRuleEngine.evaluate(request))
                .thenReturn(engineResult);

        when(fraudEvaluationRepository.save(any(FraudEvaluation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        FraudEvaluationResponse response =
                fraudEvaluationService.evaluate(request);

        assertEquals(request.getTransactionId(), response.getTransactionId());
        assertEquals("REVIEW", response.getDecision());
        assertEquals(40, response.getRiskScore());
        assertEquals(rules, response.getTriggeredRules());
        assertNotNull(response.getEvaluatedAt());

        verify(fraudRuleEngine).evaluate(request);
        verify(fraudEvaluationRepository).save(any(FraudEvaluation.class));
    }

    @Test
    void shouldPersistTriggeredRulesAsJson() throws Exception {
        FraudEvaluationRequest request = createRequest();

        List<String> rules = List.of(
                "HIGH_TRANSACTION_AMOUNT",
                "HIGH_TRANSACTION_VELOCITY"
        );

        when(fraudRuleEngine.evaluate(request))
                .thenReturn(new FraudRuleEngineResult(
                        FraudDecision.BLOCK,
                        70,
                        rules
                ));

        when(fraudEvaluationRepository.save(any(FraudEvaluation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        fraudEvaluationService.evaluate(request);

        org.mockito.ArgumentCaptor<FraudEvaluation> captor =
                org.mockito.ArgumentCaptor.forClass(FraudEvaluation.class);

        verify(fraudEvaluationRepository).save(captor.capture());

        FraudEvaluation saved = captor.getValue();

        assertEquals(request.getTransactionId(), saved.getTransactionId());
        assertEquals("BLOCK", saved.getDecision());
        assertEquals(70, saved.getRiskScore());
        assertEquals(rules, objectMapper.readValue(
                saved.getTriggeredRules(),
                objectMapper.getTypeFactory()
                        .constructCollectionType(List.class, String.class)
        ));
        assertNotNull(saved.getEvaluatedAt());
    }

    @Test
    void shouldRejectNullRequest() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> fraudEvaluationService.evaluate(null)
        );

        assertEquals(
                "Fraud evaluation request must not be null",
                exception.getMessage()
        );

        verifyNoInteractions(
                fraudRuleEngine,
                fraudEvaluationRepository
        );
    }

    @Test
    void shouldPropagateIllegalArgumentExceptionFromRuleEngine() {
        FraudEvaluationRequest request = createRequest();

        when(fraudRuleEngine.evaluate(request))
                .thenThrow(new IllegalArgumentException("Invalid evaluation data"));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> fraudEvaluationService.evaluate(request)
        );

        assertEquals("Invalid evaluation data", exception.getMessage());

        verify(fraudEvaluationRepository, never()).save(any());
    }

    @Test
    void shouldWrapUnexpectedRuleEngineException() {
        FraudEvaluationRequest request = createRequest();

        RuntimeException cause = new RuntimeException("Rule engine failed");

        when(fraudRuleEngine.evaluate(request))
                .thenThrow(cause);

        FraudEvaluationException exception = assertThrows(
                FraudEvaluationException.class,
                () -> fraudEvaluationService.evaluate(request)
        );

        assertEquals(
                "Failed to evaluate and save transaction for fraud",
                exception.getMessage()
        );
        assertSame(cause, exception.getCause());
    }

    @Test
    void shouldWrapRepositoryFailure() {
        FraudEvaluationRequest request = createRequest();

        when(fraudRuleEngine.evaluate(request))
                .thenReturn(new FraudRuleEngineResult(
                        FraudDecision.APPROVE,
                        0,
                        List.of()
                ));

        RuntimeException cause = new RuntimeException("Database unavailable");

        when(fraudEvaluationRepository.save(any(FraudEvaluation.class)))
                .thenThrow(cause);

        FraudEvaluationException exception = assertThrows(
                FraudEvaluationException.class,
                () -> fraudEvaluationService.evaluate(request)
        );

        assertEquals(
                "Failed to evaluate and save transaction for fraud",
                exception.getMessage()
        );
        assertSame(cause, exception.getCause());
    }

    @Test
    void shouldReturnExistingEvaluationByTransactionId() throws Exception {
        UUID transactionId = UUID.randomUUID();

        FraudEvaluation evaluation = createStoredEvaluation(
                transactionId,
                List.of("HIGH_TRANSACTION_AMOUNT")
        );

        when(fraudEvaluationRepository.findByTransactionId(transactionId))
                .thenReturn(Optional.of(evaluation));

        Optional<FraudEvaluationResponse> result =
                fraudEvaluationService.getEvaluationByTransactionId(transactionId);

        assertTrue(result.isPresent());

        FraudEvaluationResponse response = result.get();

        assertEquals(transactionId, response.getTransactionId());
        assertEquals("REVIEW", response.getDecision());
        assertEquals(30, response.getRiskScore());
        assertEquals(
                List.of("HIGH_TRANSACTION_AMOUNT"),
                response.getTriggeredRules()
        );
        assertNotNull(response.getEvaluatedAt());

        verify(fraudEvaluationRepository).findByTransactionId(transactionId);
    }

    @Test
    void shouldReturnEmptyWhenEvaluationDoesNotExist() {
        UUID transactionId = UUID.randomUUID();

        when(fraudEvaluationRepository.findByTransactionId(transactionId))
                .thenReturn(Optional.empty());

        Optional<FraudEvaluationResponse> result =
                fraudEvaluationService.getEvaluationByTransactionId(transactionId);

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldRejectNullTransactionIdForLookup() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> fraudEvaluationService.getEvaluationByTransactionId(null)
        );

        assertEquals(
                "Transaction ID must not be null",
                exception.getMessage()
        );

        verifyNoInteractions(fraudEvaluationRepository);
    }

    @Test
    void shouldWrapInvalidStoredTriggeredRulesJson() {
        UUID transactionId = UUID.randomUUID();

        FraudEvaluation evaluation = new FraudEvaluation();
        evaluation.setTransactionId(transactionId);
        evaluation.setDecision("REVIEW");
        evaluation.setRiskScore(30);
        evaluation.setTriggeredRules("invalid-json");
        evaluation.setEvaluatedAt(Instant.now());

        when(fraudEvaluationRepository.findByTransactionId(transactionId))
                .thenReturn(Optional.of(evaluation));

        FraudEvaluationException exception = assertThrows(
                FraudEvaluationException.class,
                () -> fraudEvaluationService.getEvaluationByTransactionId(
                        transactionId
                )
        );

        assertEquals(
                "Failed to read stored fraud evaluation rules",
                exception.getMessage()
        );
        assertNotNull(exception.getCause());
    }

    private FraudEvaluation createStoredEvaluation(
            UUID transactionId,
            List<String> rules) throws Exception {

        FraudEvaluation evaluation = new FraudEvaluation();
        evaluation.setTransactionId(transactionId);
        evaluation.setDecision("REVIEW");
        evaluation.setRiskScore(30);
        evaluation.setTriggeredRules(
                objectMapper.writeValueAsString(rules)
        );
        evaluation.setEvaluatedAt(Instant.now());

        return evaluation;
    }

    private FraudEvaluationRequest createRequest() {
        FraudEvaluationRequest request = new FraudEvaluationRequest();

        request.setTransactionId(UUID.randomUUID());
        request.setSourceAccountId(UUID.randomUUID());
        request.setDestinationAccountId(UUID.randomUUID());
        request.setCustomerId(UUID.randomUUID());
        request.setAmount(new BigDecimal("50000"));
        request.setCurrency("INR");
        request.setTransactionType("TRANSFER");

        return request;
    }
}
