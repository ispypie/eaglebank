package com.eaglebank.account;

public class AccountAccessDeniedException extends RuntimeException {
    public AccountAccessDeniedException() {
        super("Access denied");
    }
}
