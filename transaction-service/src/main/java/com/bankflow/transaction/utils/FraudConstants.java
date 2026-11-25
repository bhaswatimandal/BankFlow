package com.bankflow.transaction.utils;

public final class FraudConstants {

    private FraudConstants() {
    }

    public static final String FRAUD_API_PATH = "/api/v1/fraud";

    public static final String EVALUATE_ENDPOINT = "/evaluate";

    public static final String DECISION_APPROVE = "APPROVE";

    public static final String DECISION_REVIEW = "REVIEW";

    public static final String DECISION_BLOCK = "BLOCK";

    public static final String FRAUD_REVIEW_MESSAGE =
            "Transaction requires fraud review";

    public static final String FRAUD_BLOCK_MESSAGE =
            "Transaction blocked due to fraud risk";

    public static final String FRAUD_SERVICE_FAILURE_MESSAGE =
            "Unable to complete fraud evaluation";
}