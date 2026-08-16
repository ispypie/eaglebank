package com.eaglebank.transaction.api;

import com.eaglebank.transaction.Transaction;
import java.math.BigDecimal;
import java.time.Instant;

public record TransactionResponse(
        String id,
        BigDecimal amount,
        String currency,
        String type,
        String reference,
        String userId,
        Instant createdTimestamp) {

    public static TransactionResponse from(Transaction transaction) {
        return new TransactionResponse(
                transaction.id(),
                transaction.amount(),
                transaction.currency(),
                transaction.type(),
                transaction.reference(),
                transaction.userId(),
                transaction.createdTimestamp());
    }
}
