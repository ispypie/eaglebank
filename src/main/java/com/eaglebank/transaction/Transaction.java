package com.eaglebank.transaction;

import java.math.BigDecimal;
import java.time.Instant;

public record Transaction(
        String id,
        String accountNumber,
        String userId,
        BigDecimal amount,
        String currency,
        String type,
        String reference,
        Instant createdTimestamp) {}
