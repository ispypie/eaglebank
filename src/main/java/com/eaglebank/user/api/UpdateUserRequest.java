package com.eaglebank.user.api;

public record UpdateUserRequest(String name, AddressRequest address, String phoneNumber, String email) {}
