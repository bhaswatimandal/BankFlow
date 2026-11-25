package com.bankflow.fraud.utils;

public final class FraudConstants {

    private FraudConstants() {
        // Utility class
    }

    /*
     * Fraud rule codes.
     */
    public static final String RULE_HIGH_TRANSACTION_VELOCITY =
            "HIGH_TRANSACTION_VELOCITY";

    public static final String RULE_HIGH_TRANSACTION_AMOUNT =
            "HIGH_TRANSACTION_AMOUNT";

    public static final String RULE_REPEATED_TRANSACTION =
            "REPEATED_TRANSACTION";

    /*
     * Redis key prefixes.
     */
    public static final String REDIS_VELOCITY_KEY_PREFIX =
            "fraud:velocity:";


    /*
     * Default fraud decisions.
     */
    public static final String INVALID_DECISION_MESSAGE =
            "Fraud decision must not be null";
    

    public static final String FRAUD_API_PATH = "/api/v1/fraud";

    public static final String EVALUATE_ENDPOINT = "/evaluate";
}