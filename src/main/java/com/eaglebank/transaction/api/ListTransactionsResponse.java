package com.eaglebank.transaction.api;

import java.util.List;

public record ListTransactionsResponse(List<TransactionResponse> transactions) {}
