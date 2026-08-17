package com.eaglebank.transaction;

public record TransactionCreationResult(Transaction transaction, boolean replayed) {}
