package com.eaglebank.account.api;

import java.util.List;

public record ListBankAccountsResponse(List<BankAccountResponse> accounts) {}
