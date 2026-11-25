package com.bankflow.transaction.utils;

import com.bankflow.transaction.enums.TransactionStatus;

import java.math.BigDecimal;
import java.util.Arrays;

public final class TransactionValidator {

    private TransactionValidator() {
    }

    /**
     * Validates that source and destination accounts are different.
     */
    public static void validateAccountIds(
            java.util.UUID sourceAccountId,
            java.util.UUID destinationAccountId) {

        if (sourceAccountId.equals(destinationAccountId)) {
            throw new IllegalArgumentException(
                    TransactionConstants.SAME_ACCOUNT_MESSAGE);
        }
    }

    /**
     * Validates transaction amount during transaction creation.
     */
    public static void validateAmount(BigDecimal amount) {

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    TransactionConstants.INVALID_AMOUNT_MESSAGE);
        }
    }

    /**
     * Validates transaction status transition.
     *
     * Allowed:
     * PENDING -> COMPLETED
     * PENDING -> FAILED
     */
    public static void validateStatusTransition(
            TransactionStatus currentStatus,
            TransactionStatus newStatus) {

        if (currentStatus == newStatus) {
            throw new IllegalArgumentException(
                    TransactionConstants.SAME_STATUS_MESSAGE);
        }

        boolean validTransition =
                (currentStatus == TransactionStatus.PENDING
                        && newStatus == TransactionStatus.PROCESSING)
                ||
                (currentStatus == TransactionStatus.PROCESSING
                        && (newStatus == TransactionStatus.COMPLETED
                        || newStatus == TransactionStatus.FAILED));

        if (!validTransition) {
            throw new IllegalArgumentException(
                    TransactionConstants.INVALID_STATUS_TRANSITION_MESSAGE);
        }
    }

    /**
     * Validates pagination parameters.
     */
    public static void validatePagination(
            int page,
            int size) {

        if (page < TransactionConstants.MIN_PAGE) {
            throw new IllegalArgumentException(
                    TransactionConstants.INVALID_PAGE_MESSAGE);
        }

        if (size < TransactionConstants.MIN_PAGE_SIZE
                || size > TransactionConstants.MAX_PAGE_SIZE) {

            throw new IllegalArgumentException(
                    TransactionConstants.INVALID_PAGE_SIZE_MESSAGE);
        }
    }

    /**
     * Validates sorting parameters.
     */
    public static void validateSorting(
            String sortBy,
            String sortDirection) {

        // Both must be provided together or both must be absent.
        if ((sortBy == null && sortDirection != null)
                || (sortBy != null && sortDirection == null)) {

            throw new IllegalArgumentException(
                    TransactionConstants.SORT_PARAMETERS_REQUIRED_MESSAGE);
        }

        // No sorting requested.
        if (sortBy == null) {
            return;
        }

        if (sortBy.isBlank()) {
            throw new IllegalArgumentException(
                    TransactionConstants.EMPTY_SORT_FIELD_MESSAGE);
        }

        if (!isValidSortField(sortBy)) {
            throw new IllegalArgumentException(
                    TransactionConstants.INVALID_SORT_FIELD_MESSAGE);
        }

        if (!TransactionConstants.SORT_ASC
                .equalsIgnoreCase(sortDirection)
                && !TransactionConstants.SORT_DESC
                .equalsIgnoreCase(sortDirection)) {

            throw new IllegalArgumentException(
                    TransactionConstants.INVALID_SORT_DIRECTION_MESSAGE);
        }
    }

    /**
     * Validates minimum and maximum amount filters.
     */
    public static void validateAmountRange(
            BigDecimal minAmount,
            BigDecimal maxAmount) {

        if (minAmount != null
                && maxAmount != null
                && minAmount.compareTo(maxAmount) > 0) {

            throw new IllegalArgumentException(
                    TransactionConstants.INVALID_AMOUNT_RANGE_MESSAGE);
        }
    }

    /**
     * Checks whether the requested sorting field is allowed.
     */
    private static boolean isValidSortField(String sortBy) {

        return Arrays.asList(
                TransactionConstants.ALLOWED_SORT_FIELDS)
                .contains(sortBy);
    }
    
    
    public static void validateAccountStatus(
            String status) {

        if (!"ACTIVE".equalsIgnoreCase(status)) {
            throw new IllegalArgumentException(
                    TransactionConstants.ACCOUNT_NOT_ACTIVE_MESSAGE);
        }
    }

    public static void validateAccountCurrency(
            String accountCurrency,
            String transactionCurrency) {

        if (accountCurrency == null
                || transactionCurrency == null
                || !accountCurrency.equalsIgnoreCase(transactionCurrency)) {

            throw new IllegalArgumentException(
                    TransactionConstants.ACCOUNT_CURRENCY_MISMATCH_MESSAGE);
        }
    }
}