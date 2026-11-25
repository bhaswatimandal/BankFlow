package com.bankflow.fraud.service;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.bankflow.fraud.dto.FraudEvaluationRequest;
import com.bankflow.fraud.dto.FraudEvaluationResponse;

public interface FraudEvaluationService {

    FraudEvaluationResponse evaluate(
            FraudEvaluationRequest request);
    
    Optional<FraudEvaluationResponse> getEvaluationByTransactionId(
            UUID transactionId);

    Page<FraudEvaluationResponse> getAlerts(
            UUID customerId,
            String decision,
            Pageable pageable);
    
   

}