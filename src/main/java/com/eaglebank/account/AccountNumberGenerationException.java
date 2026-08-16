package com.eaglebank.account;

public class AccountNumberGenerationException extends RuntimeException {
    public AccountNumberGenerationException() {
        super("Failed to generate account number");
    }
}
