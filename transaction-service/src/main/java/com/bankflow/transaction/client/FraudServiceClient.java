package com.bankflow.transaction.client;

import com.bankflow.transaction.dto.FraudEvaluationRequest;
import com.bankflow.transaction.dto.FraudEvaluationResponse;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;

@Service
public class FraudServiceClient {

    private static final Logger log =
            LoggerFactory.getLogger(FraudServiceClient.class);

    private final FraudClient fraudClient;

    public FraudServiceClient(FraudClient fraudClient) {
        this.fraudClient = fraudClient;
    }

    @Retry(name = "fraudService")
    @CircuitBreaker(name = "fraudService")
    public FraudEvaluationResponse evaluateTransaction(
            FraudEvaluationRequest request) {

        log.info(
                "Calling Fraud Service for transaction evaluation. transactionId={}",
                request.getTransactionId());

        FraudEvaluationResponse response =
                fraudClient.evaluate(request);

        log.info(
                "Fraud Service evaluation successful. transactionId={}, decision={}, riskScore={}",
                response.getTransactionId(),
                response.getDecision(),
                response.getRiskScore());

        return response;
    }
}