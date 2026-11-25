package com.bankflow.transaction.utils;

public final class AuditConstants {

    private AuditConstants() {
        // Utility class
    }

    public static final String TRANSACTION_COMPLETED_EVENT =
            "TRANSACTION_COMPLETED";

    public static final String SERVICE_NAME =
            "transaction-service";

    public static final String RESOURCE_TYPE =
            "TRANSACTION";

    public static final String ACTOR_TYPE_SYSTEM =
            "SYSTEM";

    public static final String OUTCOME_SUCCESS =
            "SUCCESS";

    public static final String METADATA_TRANSACTION_TYPE =
            "transactionType";

    public static final String METADATA_CURRENCY =
            "currency";
}