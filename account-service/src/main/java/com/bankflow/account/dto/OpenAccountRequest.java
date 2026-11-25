
package com.bankflow.account.dto;

import com.bankflow.account.enums.AccountType;

import jakarta.validation.constraints.NotNull;

public class OpenAccountRequest {

    @NotNull(message = "Account type is required")
    private AccountType accountType;

    public AccountType getAccountType() {
        return accountType;
    }

    public void setAccountType(AccountType accountType) {
        this.accountType = accountType;
    }
}
