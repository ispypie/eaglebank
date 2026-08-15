package com.eaglebank.user;

import java.time.Instant;

public record User(
        String id,
        String name,
        Address address,
        String phoneNumber,
        String email,
        String passwordHash,
        Instant createdTimestamp,
        Instant updatedTimestamp) {}
