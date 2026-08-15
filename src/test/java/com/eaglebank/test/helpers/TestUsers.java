package com.eaglebank.test.helpers;

import com.eaglebank.user.Address;
import com.eaglebank.user.User;
import com.eaglebank.user.api.AddressRequest;
import com.eaglebank.user.api.CreateUserRequest;
import java.time.Instant;

public final class TestUsers {

    private TestUsers() {}

    public static class John {

        private John() {}

        public static User user() {
            var now = Instant.parse("2026-08-14T10:00:00Z");

            return new User(
                    "usr-123",
                    "John Smith",
                    new Address("1 High Street", null, null, "Manchester", "Greater Manchester", "M1 1AA"),
                    "+447700900123",
                    "john@example.com",
                    "johns-hashed-password",
                    now,
                    now);
        }

        public static CreateUserRequest createUserRequest() {
            return new CreateUserRequest(
                    "John Smith",
                    new AddressRequest("1 High Street", null, null, "Manchester", "Greater Manchester", "M1 1AA"),
                    "+447700900123",
                    "john@example.com",
                    "johnspassword");
        }
    }

    public static class Bob {

        private Bob() {}

        public static User user() {
            var now = Instant.parse("2026-08-14T10:00:00Z");

            return new User(
                    "usr-456",
                    "Bob Johnson",
                    new Address("2 High Street", null, null, "Macclesfield", "Cheshire", "M2 2BB"),
                    "+447700900456",
                    "bob@example.com",
                    "bobs-hashed-password",
                    now,
                    now);
        }

        public static CreateUserRequest createUserRequest() {
            return new CreateUserRequest(
                    "Bob Johnson",
                    new AddressRequest("2 High Street", null, null, "Macclesfield", "Cheshire", "M2 2AA"),
                    "+447700900456",
                    "bob@example.com",
                    "bobspassword");
        }
    }
}
