package com.bankflow.account.utils;

import com.bankflow.account.enums.AccountStatus;

import java.math.BigDecimal;

public final class AccountValidator {

    private AccountValidator() {
    }

    public static void validateBalance(BigDecimal balance) {

        if (balance == null) {
            throw new IllegalArgumentException(
                    AccountConstants.INVALID_BALANCE_MESSAGE);
        }

        if (balance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    AccountConstants.NEGATIVE_BALANCE_MESSAGE);
        }
    }

    public static void validateAccountIsActive(AccountStatus status) {

        if (status != AccountStatus.ACTIVE) {
            throw new IllegalArgumentException(
                    AccountConstants.ACCOUNT_NOT_ACTIVE_MESSAGE);
        }
    }

    public static void validateDebitAmount(BigDecimal amount) {

        if (amount == null
                || amount.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    AccountConstants.DEBIT_AMOUNT_INVALID_MESSAGE);
        }
    }

    public static void validateCreditAmount(BigDecimal amount) {

        if (amount == null
                || amount.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    AccountConstants.CREDIT_AMOUNT_INVALID_MESSAGE);
        }
    }

    public static void validateSufficientBalance(
            BigDecimal balance,
            BigDecimal debitAmount) {

        if (balance.compareTo(debitAmount) < 0) {
            throw new IllegalArgumentException(
                    AccountConstants.INSUFFICIENT_BALANCE_MESSAGE);
        }
    }
}
