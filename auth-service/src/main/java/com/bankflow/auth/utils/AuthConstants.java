package com.bankflow.auth.utils;

public final class AuthConstants {

    private AuthConstants() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    // Database
    public static final String AUTH_USER_TABLE = "auth_users";

    // Validation
    public static final int MIN_PASSWORD_LENGTH = 12;
    public static final int MAX_EMAIL_LENGTH = 254;
    public static final int MAX_PASSWORD_LENGTH = 72;

    // JWT
    public static final String JWT_CUSTOMER_ID_CLAIM = "customerId";
    public static final String JWT_ROLE_CLAIM = "role";
    public static final String JWT_ISSUER = "bankflow-auth";

    // API paths
    public static final String AUTH_API_BASE_PATH = "/api/v1/auth";
    public static final String REGISTER_PATH = "/register";
    public static final String LOGIN_PATH = "/login";

    // Messages
    public static final String INVALID_CREDENTIALS_MESSAGE =
            "Invalid email or password";

    public static final String USER_ALREADY_EXISTS_MESSAGE =
            "An account with this email already exists";
    
    public static final String DEFAULT_CUSTOMER_ROLE = "CUSTOMER";
    public static final String DEFAULT_USER_STATUS = "ACTIVE";

    public static final String REGISTRATION_SUCCESS_MESSAGE =
            "Registration successful";

    public static final String EMAIL_ALREADY_REGISTERED_MESSAGE =
            "An account with this email already exists";
    
    public static final String ADMIN_CUSTOMER_COUNT_PATH =
            "/admin/customers/count";
    
    public static final String CUSTOMER_ID_PATH = "/customers/{customerId}";
    
    public static final String ADMIN_CUSTOMERS_PATH = "/admin/customers";
    
    public static final String REFRESH_TOKEN_TABLE = "refresh_tokens";
 // Refresh token
    public static final String REFRESH_TOKEN_COOKIE_NAME =
            "BANKFLOW_REFRESH";
    
    public static final String REFRESH_PATH = "/refresh";
    public static final String LOGOUT_PATH = "/logout";
}