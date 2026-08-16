package com.eaglebank.user;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

import com.eaglebank.IntegrationTest;
import com.eaglebank.test.helpers.TestUsers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class UserRepositoryIT extends IntegrationTest {

    @Autowired
    private UserRepository repository;

    @Test
    void savesAndRetrievesUser() {

        var user = TestUsers.John.user();

        repository.save(user);

        var result = repository.findById(user.id());

        assertThat(result).isPresent().contains(user);
    }

    @Test
    void detectsExistingEmail() {
        var user = TestUsers.John.user();

        repository.save(user);

        assertThat(repository.existsByEmail("john@example.com")).isTrue();
        assertThat(repository.existsByEmail("missing@example.com")).isFalse();
    }

    @Test
    void findsByEmail() {
        var user = TestUsers.John.user();

        repository.save(user);

        assertThat(repository.findByEmail(user.email())).hasValue(user);

        assertThat(repository.findByEmail("nobody@example.com")).isEmpty();
    }

    @Test
    void updatesUser() {
        var user = TestUsers.John.user();

        repository.save(user);

        var updated = new User(
                user.id(),
                "John Updated",
                user.address(),
                "+447700900999",
                "john.updated@example.com",
                user.passwordHash(),
                user.createdTimestamp(),
                user.updatedTimestamp().plusSeconds(60));

        repository.update(updated);

        assertThat(repository.findById(user.id())).hasValue(updated);
    }
}
