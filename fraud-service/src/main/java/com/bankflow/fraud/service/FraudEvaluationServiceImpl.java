package com.bankflow.fraud.service;

import com.bankflow.fraud.dto.FraudEvaluationRequest;
import com.bankflow.fraud.dto.FraudEvaluationResponse;
import com.bankflow.fraud.entity.FraudEvaluation;
import com.bankflow.fraud.enums.FraudDecision;
import com.bankflow.fraud.exception.FraudEvaluationException;
import com.bankflow.fraud.repository.FraudEvaluationRepository;
import com.bankflow.fraud.rule.FraudRuleEngine;
import com.bankflow.fraud.rule.FraudRuleEngineResult;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.bankflow.fraud.dto.FraudNotificationEvent;
import com.bankflow.fraud.kafka.FraudNotificationProducer;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class FraudEvaluationServiceImpl implements FraudEvaluationService {

    private static final Logger log =
            LoggerFactory.getLogger(FraudEvaluationServiceImpl.class);

    private final FraudRuleEngine fraudRuleEngine;
    private final FraudEvaluationRepository fraudEvaluationRepository;
    private final ObjectMapper objectMapper;
    private final FraudNotificationProducer fraudNotificationProducer;


public FraudEvaluationServiceImpl(
        FraudRuleEngine fraudRuleEngine,
        FraudEvaluationRepository fraudEvaluationRepository,
        ObjectMapper objectMapper,
        FraudNotificationProducer fraudNotificationProducer) {

    this.fraudRuleEngine = fraudRuleEngine;
    this.fraudEvaluationRepository = fraudEvaluationRepository;
    this.objectMapper = objectMapper;
    this.fraudNotificationProducer = fraudNotificationProducer;
}


    @Override
    @Transactional
    public FraudEvaluationResponse evaluate(FraudEvaluationRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Fraud evaluation request must not be null");
        }

        log.info(
                "Starting fraud evaluation. transactionId={}, amount={}",
                request.getTransactionId(),
                request.getAmount());

        try {
            FraudRuleEngineResult result =
                    fraudRuleEngine.evaluate(request);

            Instant evaluatedAt = Instant.now();

            List<String> triggeredRules = result.getTriggeredRules();

            String triggeredRulesJson =
                    objectMapper.writeValueAsString(triggeredRules);

            FraudEvaluation evaluation = new FraudEvaluation();

            evaluation.setTransactionId(request.getTransactionId());
            evaluation.setCustomerId(request.getCustomerId());
            log.info(
                    "Fraud evaluation customer ID received: customerId={}",
                    request.getCustomerId());
            evaluation.setDecision(result.getDecision().name());
            evaluation.setRiskScore(result.getRiskScore());
            evaluation.setTriggeredRules(triggeredRulesJson);
            evaluation.setEvaluatedAt(evaluatedAt);

            FraudEvaluation savedEvaluation =
                    fraudEvaluationRepository.save(evaluation);

            FraudEvaluationResponse response =
                    new FraudEvaluationResponse();

            response.setTransactionId(savedEvaluation.getTransactionId());
            response.setDecision(savedEvaluation.getDecision());
            response.setRiskScore(savedEvaluation.getRiskScore());
            response.setTriggeredRules(triggeredRules);
            response.setEvaluatedAt(savedEvaluation.getEvaluatedAt());

            log.info(
                    "Fraud evaluation saved. transactionId={}, decision={}, riskScore={}",
                    response.getTransactionId(),
                    response.getDecision(),
                    response.getRiskScore());
            publishFraudNotificationAfterCommit(request, response);

            return response;

        } catch (JsonProcessingException ex) {
            log.error(
                    "Failed to serialize triggered fraud rules. transactionId={}",
                    request.getTransactionId(),
                    ex);

            throw new FraudEvaluationException(
                    "Failed to save fraud evaluation",
                    ex);

        } catch (IllegalArgumentException ex) {
            log.warn(
                    "Invalid fraud evaluation request. transactionId={}, message={}",
                    request.getTransactionId(),
                    ex.getMessage());

            throw ex;

        } catch (Exception ex) {
            log.error(
                    "Fraud evaluation or persistence failed. transactionId={}",
                    request.getTransactionId(),
                    ex);

            throw new FraudEvaluationException(
                    "Failed to evaluate and save transaction for fraud",
                    ex);
        }
    }

    // We'll add the existing-evaluation lookup method next.
    
    @Override
    @Transactional(readOnly = true)
    public Optional<FraudEvaluationResponse> getEvaluationByTransactionId(
            UUID transactionId) {

        if (transactionId == null) {
            throw new IllegalArgumentException(
                    "Transaction ID must not be null");
        }

        return fraudEvaluationRepository.findByTransactionId(transactionId)
                .map(evaluation -> {
                    FraudEvaluationResponse response =
                            new FraudEvaluationResponse();

                    response.setTransactionId(evaluation.getTransactionId());
                    response.setDecision(evaluation.getDecision());
                    response.setRiskScore(evaluation.getRiskScore());
                    response.setEvaluatedAt(evaluation.getEvaluatedAt());

                    try {
                        List<String> triggeredRules =
                                objectMapper.readValue(
                                        evaluation.getTriggeredRules(),
                                        new com.fasterxml.jackson.core.type.TypeReference<List<String>>() { }
                                );

                        response.setTriggeredRules(triggeredRules);

                    } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
                        throw new FraudEvaluationException(
                                "Failed to read stored fraud evaluation rules",
                                ex);
                    }

                    return response;
                });
    }
    

    @Override
    @Transactional(readOnly = true)
    public Page<FraudEvaluationResponse> getAlerts(
            UUID customerId,
            String decision,
            Pageable pageable) {

        if (pageable == null) {
            throw new IllegalArgumentException(
                    "Pageable must not be null");
        }

        List<String> decisions;

        if (decision == null || decision.isBlank()) {
            decisions = List.of(
                    FraudDecision.REVIEW.name(),
                    FraudDecision.BLOCK.name());
        } else {
            String normalizedDecision = decision.trim().toUpperCase();

            if (!normalizedDecision.equals(FraudDecision.REVIEW.name())
                    && !normalizedDecision.equals(FraudDecision.BLOCK.name())) {
                throw new IllegalArgumentException(
                        "Decision must be REVIEW or BLOCK");
            }

            decisions = List.of(normalizedDecision);
        }

        try {
            Page<FraudEvaluation> evaluations;

            if (customerId != null) {
                evaluations = fraudEvaluationRepository
                        .findByCustomerIdAndDecisionIn(
                                customerId,
                                decisions,
                                pageable);
            } else {
                evaluations = fraudEvaluationRepository
                        .findByDecisionIn(
                                decisions,
                                pageable);
            }

            return evaluations.map(this::mapToResponse);

        } catch (Exception ex) {
            log.error("Failed to retrieve fraud alerts", ex);

            throw new FraudEvaluationException(
                    "Failed to retrieve fraud alerts",
                    ex);
        }
    }

private FraudEvaluationResponse mapToResponse(
        FraudEvaluation evaluation) {

    try {
        FraudEvaluationResponse response =
                new FraudEvaluationResponse();

        response.setTransactionId(evaluation.getTransactionId());
        response.setDecision(evaluation.getDecision());
        response.setRiskScore(evaluation.getRiskScore());
        response.setEvaluatedAt(evaluation.getEvaluatedAt());

        List<String> triggeredRules =
                objectMapper.readValue(
                        evaluation.getTriggeredRules(),
                        new com.fasterxml.jackson.core.type.TypeReference<List<String>>() {}
                );

        response.setTriggeredRules(triggeredRules);

        return response;

    } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
        throw new FraudEvaluationException(
                "Failed to read stored fraud evaluation rules",
                ex);
    }
}

private void publishFraudNotificationAfterCommit(
        FraudEvaluationRequest request,
        FraudEvaluationResponse response) {

    String decision = response.getDecision();

    if (!"REVIEW".equalsIgnoreCase(decision)
            && !"BLOCK".equalsIgnoreCase(decision)) {
        return;
    }

    FraudNotificationEvent event = new FraudNotificationEvent();

    event.setEventId(UUID.randomUUID());
    event.setNotificationType("FRAUD_ALERT");
    event.setCustomerId(request.getCustomerId());
    event.setTransactionId(response.getTransactionId());
    event.setStatus(decision);
    event.setTimestamp(response.getEvaluatedAt());

    Runnable publishTask = () ->
            fraudNotificationProducer.publish(event);

    if (TransactionSynchronizationManager.isSynchronizationActive()) {
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        publishTask.run();
                    }
                });
    } else {
        publishTask.run();
    }
}


}