package com.bankflow.account.utils;

import com.bankflow.account.enums.AccountStatus;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class AccountValidatorTest {

    // ---------------------------------------------------------
    // validateBalance()
    // ---------------------------------------------------------

    @Test
    void shouldAcceptZeroBalance() {

        assertDoesNotThrow(() ->
                AccountValidator.validateBalance(
                        BigDecimal.ZERO));
    }

    @Test
    void shouldAcceptPositiveBalance() {

        assertDoesNotThrow(() ->
                AccountValidator.validateBalance(
                        new BigDecimal("1000.00")));
    }

    @Test
    void shouldRejectNegativeBalance() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> AccountValidator.validateBalance(
                                new BigDecimal("-100.00")));

        assertEquals(
                AccountConstants.NEGATIVE_BALANCE_MESSAGE,
                exception.getMessage());
    }

    @Test
    void shouldRejectNullBalance() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> AccountValidator.validateBalance(null));

        assertEquals(
                AccountConstants.INVALID_BALANCE_MESSAGE,
                exception.getMessage());
    }


    // ---------------------------------------------------------
    // validateAccountIsActive()
    // ---------------------------------------------------------

    @Test
    void shouldAcceptActiveAccount() {

        assertDoesNotThrow(() ->
                AccountValidator.validateAccountIsActive(
                        AccountStatus.ACTIVE));
    }

    @Test
    void shouldRejectBlockedAccount() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> AccountValidator.validateAccountIsActive(
                                AccountStatus.BLOCKED));

        assertEquals(
                AccountConstants.ACCOUNT_NOT_ACTIVE_MESSAGE,
                exception.getMessage());
    }

    @Test
    void shouldRejectClosedAccount() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> AccountValidator.validateAccountIsActive(
                                AccountStatus.CLOSED));

        assertEquals(
                AccountConstants.ACCOUNT_NOT_ACTIVE_MESSAGE,
                exception.getMessage());
    }


    // ---------------------------------------------------------
    // validateDebitAmount()
    // ---------------------------------------------------------

    @Test
    void shouldAcceptValidDebitAmount() {

        assertDoesNotThrow(() ->
                AccountValidator.validateDebitAmount(
                        new BigDecimal("500.00")));
    }

    @Test
    void shouldRejectZeroDebitAmount() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> AccountValidator.validateDebitAmount(
                                BigDecimal.ZERO));

        assertEquals(
                AccountConstants.DEBIT_AMOUNT_INVALID_MESSAGE,
                exception.getMessage());
    }

    @Test
    void shouldRejectNegativeDebitAmount() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> AccountValidator.validateDebitAmount(
                                new BigDecimal("-10.00")));

        assertEquals(
                AccountConstants.DEBIT_AMOUNT_INVALID_MESSAGE,
                exception.getMessage());
    }

    @Test
    void shouldRejectNullDebitAmount() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> AccountValidator.validateDebitAmount(null));

        assertEquals(
                AccountConstants.DEBIT_AMOUNT_INVALID_MESSAGE,
                exception.getMessage());
    }


    // ---------------------------------------------------------
    // validateCreditAmount()
    // ---------------------------------------------------------

    @Test
    void shouldAcceptValidCreditAmount() {

        assertDoesNotThrow(() ->
                AccountValidator.validateCreditAmount(
                        new BigDecimal("500.00")));
    }

    @Test
    void shouldRejectZeroCreditAmount() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> AccountValidator.validateCreditAmount(
                                BigDecimal.ZERO));

        assertEquals(
                AccountConstants.CREDIT_AMOUNT_INVALID_MESSAGE,
                exception.getMessage());
    }

    @Test
    void shouldRejectNegativeCreditAmount() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> AccountValidator.validateCreditAmount(
                                new BigDecimal("-10.00")));

        assertEquals(
                AccountConstants.CREDIT_AMOUNT_INVALID_MESSAGE,
                exception.getMessage());
    }

    @Test
    void shouldRejectNullCreditAmount() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> AccountValidator.validateCreditAmount(null));

        assertEquals(
                AccountConstants.CREDIT_AMOUNT_INVALID_MESSAGE,
                exception.getMessage());
    }


    // ---------------------------------------------------------
    // validateSufficientBalance()
    // ---------------------------------------------------------

    @Test
    void shouldAcceptSufficientBalance() {

        assertDoesNotThrow(() ->
                AccountValidator.validateSufficientBalance(
                        new BigDecimal("1000.00"),
                        new BigDecimal("500.00")));
    }

    @Test
    void shouldAcceptExactBalanceDebit() {

        assertDoesNotThrow(() ->
                AccountValidator.validateSufficientBalance(
                        new BigDecimal("1000.00"),
                        new BigDecimal("1000.00")));
    }

    @Test
    void shouldRejectInsufficientBalance() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> AccountValidator.validateSufficientBalance(
                                new BigDecimal("500.00"),
                                new BigDecimal("600.00")));

        assertEquals(
                AccountConstants.INSUFFICIENT_BALANCE_MESSAGE,
                exception.getMessage());
    }
}