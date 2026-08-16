package com.eaglebank.user;

public class UserAccessDeniedException extends RuntimeException {
    public UserAccessDeniedException() {
        super("Access denied");
    }
}
