package com.eaglebank.transaction;

public record IdempotentTransaction(Transaction transaction, String requestFingerprint) {}
