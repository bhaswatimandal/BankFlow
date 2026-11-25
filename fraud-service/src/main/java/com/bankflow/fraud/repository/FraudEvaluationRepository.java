
package com.bankflow.fraud.repository;

import com.bankflow.fraud.entity.FraudEvaluation;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface FraudEvaluationRepository
extends JpaRepository<FraudEvaluation, UUID> {

Optional<FraudEvaluation> findByTransactionId(UUID transactionId);

// Customer-specific fraud alerts
Page<FraudEvaluation> findByCustomerIdAndDecisionIn(
    UUID customerId,
    Collection<String> decisions,
    Pageable pageable);

// System-wide fraud alerts for Admin and Operator
Page<FraudEvaluation> findByDecisionIn(
    Collection<String> decisions,
    Pageable pageable);
}