package com.eaglebank.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.Mockito.*;

import com.eaglebank.account.AccountRepository;
import com.eaglebank.test.helpers.TestUsers;
import com.eaglebank.user.api.AddressRequest;
import com.eaglebank.user.api.UpdateUserRequest;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AccountRepository accountRepository;

    @Test
    void createsUser() {
        var now = Instant.parse("2026-08-14T10:00:00Z");
        var clock = Clock.fixed(now, ZoneOffset.UTC);

        var service = new UserService(userRepository, passwordEncoder, clock, accountRepository);

        var request = TestUsers.John.createUserRequest();

        when(passwordEncoder.encode("johnspassword")).thenReturn("johns-hashed-password");

        var response = service.create(request);

        var captor = ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(captor.capture());

        var savedUser = captor.getValue();

        assertThat(savedUser.id()).startsWith("usr-");
        assertThat(savedUser.name()).isEqualTo(request.name());
        assertThat(savedUser.email()).isEqualTo(request.email());
        assertThat(savedUser.passwordHash()).isEqualTo("johns-hashed-password");
        assertThat(savedUser.createdTimestamp()).isEqualTo(now);
        assertThat(savedUser.updatedTimestamp()).isEqualTo(now);

        assertThat(response).isEqualTo(savedUser);
    }

    @Test
    void rejectsDuplicateEmail() {
        var now = Instant.parse("2026-08-14T10:00:00Z");
        var clock = Clock.fixed(now, ZoneOffset.UTC);

        var service = new UserService(userRepository, passwordEncoder, clock, accountRepository);

        var request = TestUsers.John.createUserRequest();

        when(userRepository.existsByEmail("john@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request)).isInstanceOf(UserAlreadyExistsException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void getsUser() {
        var now = Instant.parse("2026-08-14T10:00:00Z");
        var clock = Clock.fixed(now, ZoneOffset.UTC);

        var service = new UserService(userRepository, passwordEncoder, clock, accountRepository);
        var user = TestUsers.John.user();

        when(userRepository.findById(user.id())).thenReturn(Optional.of(user));

        var result = service.get(user.id(), user.id());

        assertThat(result).isEqualTo(user);
    }

    @Test
    void rejectsMissingUser() {
        var now = Instant.parse("2026-08-14T10:00:00Z");
        var clock = Clock.fixed(now, ZoneOffset.UTC);

        var service = new UserService(userRepository, passwordEncoder, clock, accountRepository);

        when(userRepository.findById("usr-missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get("usr-missing", "usr-missing")).isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void rejectsAccessToAnotherUser() {
        var now = Instant.parse("2026-08-14T10:00:00Z");
        var clock = Clock.fixed(now, ZoneOffset.UTC);

        var service = new UserService(userRepository, passwordEncoder, clock, accountRepository);

        var user = TestUsers.John.user();

        when(userRepository.findById(user.id())).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.get("usr-someoneelse", user.id()))
                .isInstanceOf(UserAccessDeniedException.class);
    }

    @Test
    void updatesUser() {
        var now = Instant.parse("2026-08-14T10:00:00Z");
        var clock = Clock.fixed(now, ZoneOffset.UTC);

        var service = new UserService(userRepository, passwordEncoder, clock, accountRepository);

        var user = TestUsers.John.user();

        when(userRepository.findById(user.id())).thenReturn(Optional.of(user));

        var request = new UpdateUserRequest(
                "John Updated",
                new AddressRequest("2 High Street", null, null, "Manchester", "Greater Manchester", "M1 2AA"),
                "+447700900999",
                "john.updated@example.com");

        var result = service.update(user.id(), user.id(), request);

        var captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).update(captor.capture());

        var updated = captor.getValue();

        assertThat(updated.id()).isEqualTo(user.id());
        assertThat(updated.name()).isEqualTo("John Updated");
        assertThat(updated.address().line1()).isEqualTo("2 High Street");
        assertThat(updated.phoneNumber()).isEqualTo("+447700900999");
        assertThat(updated.email()).isEqualTo("john.updated@example.com");
        assertThat(updated.passwordHash()).isEqualTo(user.passwordHash());
        assertThat(updated.createdTimestamp()).isEqualTo(user.createdTimestamp());
        assertThat(updated.updatedTimestamp()).isEqualTo(now);

        assertThat(result).isEqualTo(updated);
    }

    @Test
    void retainsUnspecifiedFieldsWhenUpdatingUser() {
        var now = Instant.parse("2026-08-14T10:00:00Z");
        var clock = Clock.fixed(now, ZoneOffset.UTC);

        var service = new UserService(userRepository, passwordEncoder, clock, accountRepository);

        var user = TestUsers.John.user();

        when(userRepository.findById(user.id())).thenReturn(Optional.of(user));

        var request = new UpdateUserRequest("John Updated", null, null, null);

        var result = service.update(user.id(), user.id(), request);

        assertThat(result.name()).isEqualTo("John Updated");
        assertThat(result.address()).isEqualTo(user.address());
        assertThat(result.phoneNumber()).isEqualTo(user.phoneNumber());
        assertThat(result.email()).isEqualTo(user.email());
    }
}
