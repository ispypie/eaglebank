package com.eaglebank.account;

import java.math.BigDecimal;
import java.time.Instant;

public record BankAccount(
        String accountNumber,
        String userId,
        String sortCode,
        String name,
        String accountType,
        BigDecimal balance,
        String currency,
        Instant createdTimestamp,
        Instant updatedTimestamp) {}
