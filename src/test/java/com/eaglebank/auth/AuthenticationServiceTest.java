package com.eaglebank.auth;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.eaglebank.test.helpers.TestUsers;
import com.eaglebank.user.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Test
    void authenticatesUser() {
        var user = TestUsers.John.user();

        when(userRepository.findByEmail(user.email())).thenReturn(Optional.of(user));

        when(passwordEncoder.matches("johnspassword", user.passwordHash())).thenReturn(true);

        when(jwtService.generateToken(user.id())).thenReturn("jwt-token");

        var service = new AuthenticationService(userRepository, passwordEncoder, jwtService);

        var token = service.authenticate(user.email(), "johnspassword");

        assertThat(token).isEqualTo("jwt-token");
    }

    @Test
    void rejectsInvalidEmail() {
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        var service = new AuthenticationService(userRepository, passwordEncoder, jwtService);

        assertThatThrownBy(() -> service.authenticate("missing@example.com", "password"))
                .isInstanceOf(InvalidCredentialsException.class);

        verifyNoInteractions(passwordEncoder);
        verifyNoInteractions(jwtService);
    }

    @Test
    void rejectsInvalidPassword() {
        var user = TestUsers.John.user();

        when(userRepository.findByEmail(user.email())).thenReturn(Optional.of(user));

        when(passwordEncoder.matches("wrong-password", user.passwordHash())).thenReturn(false);

        var service = new AuthenticationService(userRepository, passwordEncoder, jwtService);

        assertThatThrownBy(() -> service.authenticate(user.email(), "wrong-password"))
                .isInstanceOf(InvalidCredentialsException.class);

        verifyNoInteractions(jwtService);
    }
}
