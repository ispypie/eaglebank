package com.eaglebank.user.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;

public record UpdateUserRequest(
        @Pattern(regexp = ".*\\S.*") String name,
        @Valid AddressRequest address,
        @Pattern(regexp = "^\\+[1-9]\\d{1,14}$") String phoneNumber,
        @Pattern(regexp = ".*\\S.*") @Email String email) {}
