package com.bankflow.account.utils;

public final class AccountConstants {

    private AccountConstants() {
    }

    // API paths

    public static final String ACCOUNT_API_PATH =
            "/api/v1/accounts";

    public static final String ACCOUNT_ID_PATH =
            "/{accountId}";

    public static final String CUSTOMER_ID_PATH =
            "/customer/{customerId}";

    public static final String BALANCE_PATH =
            "/{accountId}/balance";

    public static final String STATUS_PATH =
            "/{accountId}/status";
    
    public static final String DEBIT_PATH =
            "/{accountId}/debit";

    public static final String CREDIT_PATH =
            "/{accountId}/credit";
    
    public static final String JWT_CUSTOMER_ID_CLAIM = "customerId";

    public static final String CUSTOMER_ACCESS_DENIED_MESSAGE =
            "You are not authorized to access this customer's resources";


    // Account validation messages

    public static final String ACCOUNT_NOT_FOUND_MESSAGE =
            "Account not found";

    public static final String ACCOUNT_NUMBER_ALREADY_EXISTS_MESSAGE =
            "Account number already exists";

    public static final String ACCOUNT_NUMBER_EMPTY_MESSAGE =
            "Account number cannot be empty";

    public static final String NEGATIVE_BALANCE_MESSAGE =
            "Account balance cannot be negative";

    public static final String INVALID_BALANCE_MESSAGE =
            "Account balance must be greater than zero";

    public static final String ACCOUNT_NOT_ACTIVE_MESSAGE =
            "Account is not active";

    public static final String ACCOUNT_ALREADY_CLOSED_MESSAGE =
            "Account is already closed";

    public static final String ACCOUNT_ALREADY_BLOCKED_MESSAGE =
            "Account is already blocked";


    // Account operation messages

    public static final String INSUFFICIENT_BALANCE_MESSAGE =
            "Insufficient account balance";

    public static final String DEBIT_AMOUNT_INVALID_MESSAGE =
            "Debit amount must be greater than zero";

    public static final String CREDIT_AMOUNT_INVALID_MESSAGE =
            "Credit amount must be greater than zero";


    // Error messages

    public static final String VALIDATION_FAILED_MESSAGE =
            "Validation failed";

    public static final String INVALID_REQUEST_MESSAGE =
            "Invalid request body";

    public static final String DATABASE_ERROR_MESSAGE =
            "An internal database error occurred";

    public static final String INTERNAL_SERVER_ERROR_MESSAGE =
            "An unexpected error occurred";

    public static final String ACCOUNT_MODIFIED_MESSAGE =
            "Account was modified by another request. Please retry.";
    public static final String INVALID_PARAMETER_MESSAGE =
            "Invalid value for parameter";

    public static final String MISSING_PATH_VARIABLE_MESSAGE =
            "Missing path variable";

    public static final String METHOD_NOT_SUPPORTED_MESSAGE =
            "HTTP method is not supported for this endpoint";

    public static final String ENDPOINT_NOT_FOUND_MESSAGE =
            "Endpoint not found";
    
    public static final String OPERATION_TYPE_DEBIT = "DEBIT";

    public static final String OPERATION_TYPE_CREDIT = "CREDIT";

    public static final String OPERATION_STATUS_COMPLETED = "COMPLETED";
    
    public static final String ACCOUNT_NUMBER_PATH = "/number/{accountNumber}";
    
    public static final String OPEN_ACCOUNT_PATH = "/open";
}
