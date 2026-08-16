package com.eaglebank.transaction.api;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record CreateTransactionRequest(
        @NotNull @DecimalMin("0.00") @DecimalMax("10000.00") @Digits(integer = 5, fraction = 2)
        BigDecimal amount,

        @NotBlank @Pattern(regexp = "GBP") String currency,

        @NotBlank @Pattern(regexp = "deposit|withdrawal") String type,

        String reference) {}
