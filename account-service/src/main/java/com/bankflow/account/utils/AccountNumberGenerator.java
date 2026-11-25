
package com.bankflow.account.utils;

import java.security.SecureRandom;

public final class AccountNumberGenerator {

    private static final String ACCOUNT_PREFIX = "ACC";
    private static final int ACCOUNT_NUMBER_LENGTH = 10;

    private static final SecureRandom SECURE_RANDOM =
            new SecureRandom();

    private AccountNumberGenerator() {
        // Utility class
    }

    public static String generateAccountNumber() {

        StringBuilder accountNumber = new StringBuilder(
                ACCOUNT_PREFIX
        );

        for (int index = 0; index < ACCOUNT_NUMBER_LENGTH; index++) {
            accountNumber.append(SECURE_RANDOM.nextInt(10));
        }

        return accountNumber.toString();
    }
}
