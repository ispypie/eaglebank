package com.eaglebank.account.api;

import jakarta.validation.constraints.NotBlank;

public record CreateBankAccountRequest(
        @NotBlank String name, @NotBlank String accountType) {}
