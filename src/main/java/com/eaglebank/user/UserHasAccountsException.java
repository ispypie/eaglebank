package com.eaglebank.user;

public class UserHasAccountsException extends RuntimeException {
    public UserHasAccountsException() {
        super("User has accounts");
    }
}
