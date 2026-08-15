package com.eaglebank.user;

import com.eaglebank.user.api.CreateUserRequest;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, Clock clock) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    public User create(CreateUserRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new UserAlreadyExistsException(request.email());
        }

        var now = Instant.now(clock);

        var user = new User(
                "usr-" + UUID.randomUUID().toString().replace("-", ""),
                request.name(),
                new Address(
                        request.address().line1(),
                        request.address().line2(),
                        request.address().line3(),
                        request.address().town(),
                        request.address().county(),
                        request.address().postcode()),
                request.phoneNumber(),
                request.email(),
                passwordEncoder.encode(request.password()),
                now,
                now);

        userRepository.save(user);

        return user;
    }
}
