package com.bankflow.transaction.utils;

import com.bankflow.transaction.enums.TransactionStatus;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TransactionValidatorTest {

    // ---------------------------------------------------------
    // Account ID Validation
    // ---------------------------------------------------------

    @Test
    void testValidateAccountIdsWithDifferentAccounts() {

        UUID sourceAccountId =
                UUID.fromString(
                        "550e8400-e29b-41d4-a716-446655440001");

        UUID destinationAccountId =
                UUID.fromString(
                        "550e8400-e29b-41d4-a716-446655440002");

        assertDoesNotThrow(() ->
                TransactionValidator.validateAccountIds(
                        sourceAccountId,
                        destinationAccountId));
    }

    @Test
    void testValidateAccountIdsWithSameAccounts() {

        UUID accountId =
                UUID.fromString(
                        "550e8400-e29b-41d4-a716-446655440001");

        assertThrows(
                IllegalArgumentException.class,
                () -> TransactionValidator.validateAccountIds(
                        accountId,
                        accountId));
    }

    // ---------------------------------------------------------
    // Amount Validation
    // ---------------------------------------------------------

    @Test
    void testValidateAmountWithValidAmount() {

        assertDoesNotThrow(() ->
                TransactionValidator.validateAmount(
                        new BigDecimal("1000.00")));
    }

    @Test
    void testValidateAmountWithZeroAmount() {

        assertThrows(
                IllegalArgumentException.class,
                () -> TransactionValidator.validateAmount(
                        BigDecimal.ZERO));
    }

    @Test
    void testValidateAmountWithNegativeAmount() {

        assertThrows(
                IllegalArgumentException.class,
                () -> TransactionValidator.validateAmount(
                        new BigDecimal("-100.00")));
    }

    @Test
    void testValidateAmountWithNullAmount() {

        assertThrows(
                IllegalArgumentException.class,
                () -> TransactionValidator.validateAmount(null));
    }

    // ---------------------------------------------------------
    // Status Transition Validation
    // ---------------------------------------------------------

    @Test
    void testValidateStatusTransitionFromPendingToProcessing() {

        assertDoesNotThrow(() ->
                TransactionValidator.validateStatusTransition(
                        TransactionStatus.PENDING,
                        TransactionStatus.PROCESSING));
    }

    @Test
    void testValidateStatusTransitionFromPendingToFailed() {

        assertThrows(
                IllegalArgumentException.class,
                () -> TransactionValidator.validateStatusTransition(
                        TransactionStatus.PENDING,
                        TransactionStatus.FAILED));
    }

    @Test
    void testValidateStatusTransitionWithSameStatus() {

        assertThrows(
                IllegalArgumentException.class,
                () -> TransactionValidator.validateStatusTransition(
                        TransactionStatus.PENDING,
                        TransactionStatus.PENDING));
    }

    @Test
    void testValidateStatusTransitionWhenCurrentStatusIsNotPending() {

        assertThrows(
                IllegalArgumentException.class,
                () -> TransactionValidator.validateStatusTransition(
                        TransactionStatus.COMPLETED,
                        TransactionStatus.FAILED));
    }

    // ---------------------------------------------------------
    // Pagination Validation
    // ---------------------------------------------------------

    @Test
    void testValidatePaginationWithValidValues() {

        assertDoesNotThrow(() ->
                TransactionValidator.validatePagination(
                        0,
                        10));
    }

    @Test
    void testValidatePaginationWithNegativePage() {

        assertThrows(
                IllegalArgumentException.class,
                () -> TransactionValidator.validatePagination(
                        -1,
                        10));
    }

    @Test
    void testValidatePaginationWithZeroPageSize() {

        assertThrows(
                IllegalArgumentException.class,
                () -> TransactionValidator.validatePagination(
                        0,
                        0));
    }

    @Test
    void testValidatePaginationWithPageSizeGreaterThanMaximum() {

        assertThrows(
                IllegalArgumentException.class,
                () -> TransactionValidator.validatePagination(
                        0,
                        TransactionConstants.MAX_PAGE_SIZE + 1));
    }

    // ---------------------------------------------------------
    // Sorting Validation
    // ---------------------------------------------------------

    @Test
    void testValidateSortingWithNoSortingParameters() {

        assertDoesNotThrow(() ->
                TransactionValidator.validateSorting(
                        null,
                        null));
    }

    @Test
    void testValidateSortingWithValidAscendingSort() {

        assertDoesNotThrow(() ->
                TransactionValidator.validateSorting(
                        "amount",
                        "asc"));
    }

    @Test
    void testValidateSortingWithValidDescendingSort() {

        assertDoesNotThrow(() ->
                TransactionValidator.validateSorting(
                        "amount",
                        "desc"));
    }

    @Test
    void testValidateSortingWithInvalidSortField() {

        assertThrows(
                IllegalArgumentException.class,
                () -> TransactionValidator.validateSorting(
                        "invalidField",
                        "asc"));
    }

    @Test
    void testValidateSortingWithInvalidSortDirection() {

        assertThrows(
                IllegalArgumentException.class,
                () -> TransactionValidator.validateSorting(
                        "amount",
                        "invalid"));
    }

    @Test
    void testValidateSortingWithMissingSortDirection() {

        assertThrows(
                IllegalArgumentException.class,
                () -> TransactionValidator.validateSorting(
                        "amount",
                        null));
    }

    @Test
    void testValidateSortingWithMissingSortField() {

        assertThrows(
                IllegalArgumentException.class,
                () -> TransactionValidator.validateSorting(
                        null,
                        "asc"));
    }

    @Test
    void testValidateSortingWithEmptySortField() {

        assertThrows(
                IllegalArgumentException.class,
                () -> TransactionValidator.validateSorting(
                        "",
                        "asc"));
    }

    // ---------------------------------------------------------
    // Amount Range Validation
    // ---------------------------------------------------------

    @Test
    void testValidateAmountRangeWithValidRange() {

        assertDoesNotThrow(() ->
                TransactionValidator.validateAmountRange(
                        new BigDecimal("1000.00"),
                        new BigDecimal("5000.00")));
    }

    @Test
    void testValidateAmountRangeWithInvalidRange() {

        assertThrows(
                IllegalArgumentException.class,
                () -> TransactionValidator.validateAmountRange(
                        new BigDecimal("5000.00"),
                        new BigDecimal("1000.00")));
    }

    @Test
    void testValidateAmountRangeWithNullMinimumAmount() {

        assertDoesNotThrow(() ->
                TransactionValidator.validateAmountRange(
                        null,
                        new BigDecimal("5000.00")));
    }

    @Test
    void testValidateAmountRangeWithNullMaximumAmount() {

        assertDoesNotThrow(() ->
                TransactionValidator.validateAmountRange(
                        new BigDecimal("1000.00"),
                        null));
    }

    @Test
    void testValidateAmountRangeWithBothAmountsNull() {

        assertDoesNotThrow(() ->
                TransactionValidator.validateAmountRange(
                        null,
                        null));
    }
}