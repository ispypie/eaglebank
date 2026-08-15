package com.eaglebank.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.Mockito.*;

import com.eaglebank.test.helpers.TestUsers;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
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

    @Test
    void createsUser() {
        var now = Instant.parse("2026-08-14T10:00:00Z");
        var clock = Clock.fixed(now, ZoneOffset.UTC);

        var service = new UserService(userRepository, passwordEncoder, clock);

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

        var service = new UserService(userRepository, passwordEncoder, clock);

        var request = TestUsers.John.createUserRequest();

        when(userRepository.existsByEmail("john@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request)).isInstanceOf(UserAlreadyExistsException.class);

        verify(userRepository, never()).save(any());
    }
}
