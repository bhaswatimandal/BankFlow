package com.bankflow.transaction.client;

import com.bankflow.transaction.dto.FraudEvaluationRequest;
import com.bankflow.transaction.dto.FraudEvaluationResponse;
import com.bankflow.transaction.utils.FraudConstants;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

@HttpExchange(FraudConstants.FRAUD_API_PATH)
public interface FraudClient {

    @PostExchange(FraudConstants.EVALUATE_ENDPOINT)
    FraudEvaluationResponse evaluate(
            @RequestBody FraudEvaluationRequest request);
}