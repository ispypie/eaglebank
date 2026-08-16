package com.eaglebank.account.api;

import com.eaglebank.account.BankAccount;
import java.math.BigDecimal;
import java.time.Instant;

public record BankAccountResponse(
        String accountNumber,
        String sortCode,
        String name,
        String accountType,
        BigDecimal balance,
        String currency,
        Instant createdTimestamp,
        Instant updatedTimestamp) {

    public static BankAccountResponse from(BankAccount account) {
        return new BankAccountResponse(
                account.accountNumber(),
                account.sortCode(),
                account.name(),
                account.accountType(),
                account.balance(),
                account.currency(),
                account.createdTimestamp(),
                account.updatedTimestamp());
    }
}
