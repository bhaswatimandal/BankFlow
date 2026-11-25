package com.bankflow.audit.utils;

public final class AuditConstants {

    private AuditConstants() {
    }

    public static final String AUDIT_TOPIC = "bankflow.audit";

    public static final String AUDIT_RETRY_TOPIC =
            "bankflow.audit.retry";

    public static final String AUDIT_DLT_TOPIC =
            "bankflow.audit.dlt";

    public static final String AUDIT_CONSUMER_GROUP =
            "audit-log-service-group";

    public static final String OUTCOME_SUCCESS = "SUCCESS";

    public static final String OUTCOME_FAILED = "FAILED";

    public static final String ACTOR_TYPE_CUSTOMER = "CUSTOMER";

    public static final String ACTOR_TYPE_ADMIN = "ADMIN";

    public static final String ACTOR_TYPE_SYSTEM = "SYSTEM";
    
    public static final String CUSTOMER_ISSUE_TOPIC =
            "bankflow.customer-issues";

    public static final String CUSTOMER_ISSUE_CONSUMER_GROUP =
            "audit-customer-issue-group";

    public static final String CUSTOMER_ISSUE_SERVICE_NAME =
            "CUSTOMER_ISSUE_SERVICE";

    public static final String RESOURCE_TYPE_CUSTOMER_ISSUE =
            "CUSTOMER_ISSUE";
    
    public static final String AUDIT_LOG_API_PATH = "/api/v1/audit-logs";
}