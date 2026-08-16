package com.eaglebank.account.api;

import jakarta.validation.constraints.Pattern;

public record UpdateBankAccountRequest(
        @Pattern(regexp = ".*\\S.*") String name,
        @Pattern(regexp = "personal") String accountType) {}
