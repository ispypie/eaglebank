package com.eaglebank.user.api;

import com.eaglebank.user.User;
import java.time.Instant;

public record UserResponse(
        String id,
        String name,
        AddressResponse address,
        String phoneNumber,
        String email,
        Instant createdTimestamp,
        Instant updatedTimestamp) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.id(),
                user.name(),
                AddressResponse.from(user.address()),
                user.phoneNumber(),
                user.email(),
                user.createdTimestamp(),
                user.updatedTimestamp());
    }
}
