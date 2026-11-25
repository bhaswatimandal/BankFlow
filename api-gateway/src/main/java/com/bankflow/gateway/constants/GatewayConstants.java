
package com.bankflow.gateway.constants;

public final class GatewayConstants {

    private GatewayConstants() {
        throw new UnsupportedOperationException(
                "Utility class cannot be instantiated");
    }

    // JWT
    public static final String JWT_SECRET_PROPERTY =
            "${bankflow.jwt.secret}";

    public static final String JWT_ISSUER_PROPERTY =
            "${bankflow.jwt.issuer}";

    public static final String JWT_ISSUER = "bankflow-auth";

    public static final String JWT_ROLE_CLAIM = "role";

    public static final String JWT_CUSTOMER_ID_CLAIM = "customerId";

    public static final String JWT_ALGORITHM = "HmacSHA256";

    public static final int JWT_MINIMUM_SECRET_LENGTH = 32;

    // Public endpoints
    public static final String AUTH_REGISTER_PATH =
            "/api/v1/auth/register";

    public static final String AUTH_LOGIN_PATH =
            "/api/v1/auth/login";

    public static final String HEALTH_PATH =
            "/actuator/health";
    
 // JWT roles
    public static final String ROLE_CUSTOMER = "CUSTOMER";
    public static final String ROLE_OPERATOR = "OPERATOR";
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_AI_SERVICE = "AI_SERVICE";

    // Account API paths
    public static final String ACCOUNT_API_PATH = "/api/v1/accounts/**";
    public static final String INTERNAL_ACCOUNT_PATH =
            "/api/v1/accounts/internal/**";

    // Transaction API paths
    public static final String TRANSACTION_API_PATH =
            "/api/v1/transactions/**";

    // Fraud API paths
    public static final String FRAUD_API_PATH = "/api/v1/fraud/**";

    // Customer Issue API paths
    public static final String CUSTOMER_ISSUE_API_PATH =
            "/api/v1/customer-issues/**";

    public static final String CUSTOMER_ASSISTANT_API_PATH =
            "/api/v1/customer-assistant/**";

    // Notification API paths
    public static final String NOTIFICATION_API_PATH =
            "/api/v1/notifications/**";
    
 // Customer Issue API endpoints
    public static final String CUSTOMER_ISSUE_BASE_PATH =
            "/api/v1/customer-issues";

    public static final String CUSTOMER_ISSUE_BY_ID_PATH =
            "/api/v1/customer-issues/*";

    public static final String CUSTOMER_ISSUE_STATUS_PATH =
            "/api/v1/customer-issues/*/status";

    public static final String CUSTOMER_ISSUE_ASSIGN_PATH =
            "/api/v1/customer-issues/*/assign";

    public static final String CUSTOMER_ISSUE_RESOLVE_PATH =
            "/api/v1/customer-issues/*/resolve";
    
 // Correlation ID
    public static final String CORRELATION_ID_HEADER =
            "X-Correlation-ID";
    
    public static final String AUTH_REFRESH_PATH =
            "/api/v1/auth/refresh";

    public static final String AUTH_LOGOUT_PATH =
            "/api/v1/auth/logout";
}
