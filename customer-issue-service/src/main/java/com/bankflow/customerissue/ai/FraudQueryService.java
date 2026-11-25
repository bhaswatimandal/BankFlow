package com.bankflow.customerissue.ai;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.bankflow.customerissue.client.FraudServiceClient;
import com.bankflow.customerissue.dto.FraudEvaluationResponse;

@Service
public class FraudQueryService {

    private static final Logger logger =
            LoggerFactory.getLogger(FraudQueryService.class);

    private final FraudServiceClient fraudServiceClient;

    public FraudQueryService(FraudServiceClient fraudServiceClient) {
        this.fraudServiceClient = fraudServiceClient;
    }

    public boolean isFraudQuery(String message) {

        if (message == null || message.isBlank()) {
            return false;
        }

        String normalizedMessage =
                message.toLowerCase(Locale.ROOT);

        return normalizedMessage.contains("fraud")
                || normalizedMessage.contains("suspicious transaction")
                || normalizedMessage.contains("risk score")
                || normalizedMessage.contains("fraud score")
                || normalizedMessage.contains("blocked transaction")
                || normalizedMessage.contains("fraud detection")
                || normalizedMessage.contains("flagged as suspicious")
                || normalizedMessage.contains("unrecognized transaction");
    }

    public Optional<FraudEvaluationResponse> getEvaluation(
            UUID transactionId) {

        if (transactionId == null) {
            throw new IllegalArgumentException(
                    "Transaction ID cannot be null");
        }

        logger.debug("Retrieving fraud evaluation");

        return fraudServiceClient.getEvaluationByTransactionId(
                transactionId);
    }
}