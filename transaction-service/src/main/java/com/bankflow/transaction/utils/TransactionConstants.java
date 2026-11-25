package com.bankflow.transaction.utils;

public final class TransactionConstants {

    private TransactionConstants() {
    }

    // API

    public static final String TRANSACTION_API_PATH =
            "/api/v1/transactions";

    public static final String TRANSACTION_ID_PATH =
            "/{transactionId}";

    public static final String TRANSACTION_STATUS_PATH =
            "/{transactionId}/status";

    public static final String PAGE_PARAM = "page";

    public static final String SIZE_PARAM = "size";

    public static final String DEFAULT_PAGE = "0";

    public static final String DEFAULT_PAGE_SIZE = "10";


    // Transaction validation messages

    public static final String SAME_ACCOUNT_MESSAGE =
            "Source and destination accounts cannot be the same";

    public static final String TRANSACTION_NOT_FOUND_MESSAGE =
            "Transaction not found";

    public static final String STATUS_CANNOT_BE_CHANGED_MESSAGE =
            "Transaction status cannot be changed once it is completed or failed";

    public static final String INVALID_STATUS_TRANSITION_MESSAGE =
            "Invalid transaction status transition";

    public static final String INVALID_AMOUNT_MESSAGE =
            "Transaction amount must be greater than zero";

    public static final String SAME_STATUS_MESSAGE =
            "Transaction is already in the requested status";

    public static final String INVALID_AMOUNT_RANGE_MESSAGE =
            "Minimum amount cannot be greater than maximum amount";


    // Sorting

    public static final String SORT_CREATED_AT = "createdAt";

    public static final String SORT_UPDATED_AT = "updatedAt";

    public static final String SORT_AMOUNT = "amount";

    public static final String SORT_CURRENCY = "currency";

    public static final String SORT_TYPE = "type";

    public static final String SORT_STATUS = "status";

    public static final String DEFAULT_SORT_FIELD = "createdAt";

    public static final String DEFAULT_TIE_BREAKER_SORT_FIELD = "id";

    public static final String SORT_ASC = "asc";

    public static final String SORT_DESC = "desc";

    public static final String[] ALLOWED_SORT_FIELDS = {
            SORT_AMOUNT,
            SORT_CURRENCY,
            SORT_TYPE,
            SORT_STATUS,
            SORT_CREATED_AT,
            SORT_UPDATED_AT
    };

    public static final String INVALID_SORT_FIELD_MESSAGE =
            "Invalid sort field";

    public static final String SORT_PARAMETERS_REQUIRED_MESSAGE =
            "Both sortBy and sortDirection must be provided together";

    public static final String INVALID_SORT_DIRECTION_MESSAGE =
            "Sort direction must be either asc or desc";

    public static final String EMPTY_SORT_FIELD_MESSAGE =
            "Sort field cannot be empty";


    // Pagination

    public static final int MIN_PAGE = 0;

    public static final int MIN_PAGE_SIZE = 1;

    public static final int MAX_PAGE_SIZE = 100;

    public static final String INVALID_PAGE_MESSAGE =
            "Page number cannot be negative";

    public static final String INVALID_PAGE_SIZE_MESSAGE =
            "Page size must be between 1 and 100";


    // Error messages

    public static final String DATABASE_ERROR_MESSAGE =
            "An internal database error occurred";

    public static final String INTERNAL_SERVER_ERROR_MESSAGE =
            "An unexpected error occurred";

    public static final String DUPLICATE_TRANSACTION_MESSAGE =
            "Transaction already exists";

    public static final String VALIDATION_FAILED_MESSAGE =
            "Validation failed";

    public static final String INVALID_REQUEST_MESSAGE =
            "Invalid request body";

    public static final String TRANSACTION_MODIFIED_MESSAGE =
            "Transaction was modified by another request. Please retry.";
    
    public static final String ACCOUNT_NOT_FOUND_MESSAGE =
            "Account not found";
    
    public static final String ACCOUNT_NOT_ACTIVE_MESSAGE =
            "Account is not active";

    public static final String ACCOUNT_CURRENCY_MISMATCH_MESSAGE =
            "Account currency does not match transaction currency";
    
    public static final String ACCOUNT_SERVICE_UNAVAILABLE_MESSAGE =
            "Account service is temporarily unavailable";
    
    public static final String RECENT_TRANSACTIONS_PATH = "/recent";

    public static final String ACCOUNT_IDS_PARAM = "accountIds";

    public static final String LIMIT_PARAM = "limit";

    public static final String DEFAULT_RECENT_TRANSACTIONS_LIMIT = "5";
}