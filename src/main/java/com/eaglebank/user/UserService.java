package com.eaglebank.user;

import com.eaglebank.account.AccountRepository;
import com.eaglebank.user.api.CreateUserRequest;
import com.eaglebank.user.api.UpdateUserRequest;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final AccountRepository accountRepository;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            Clock clock,
            AccountRepository accountRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.accountRepository = accountRepository;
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

        try {
            userRepository.save(user);
        } catch (DuplicateKeyException exception) {
            throw new UserAlreadyExistsException(request.email());
        }

        return user;
    }

    public User get(String authenticatedUserId, String userId) {
        var user = userRepository.findById(userId).orElseThrow(UserNotFoundException::new);

        if (!user.id().equals(authenticatedUserId)) {
            throw new UserAccessDeniedException();
        }

        return user;
    }

    public User update(String authenticatedUserId, String userId, UpdateUserRequest request) {

        var user = get(authenticatedUserId, userId);
        var now = Instant.now(clock);

        var updated = new User(
                user.id(),
                request.name() != null ? request.name() : user.name(),
                request.address() != null
                        ? new Address(
                                request.address().line1(),
                                request.address().line2(),
                                request.address().line3(),
                                request.address().town(),
                                request.address().county(),
                                request.address().postcode())
                        : user.address(),
                request.phoneNumber() != null ? request.phoneNumber() : user.phoneNumber(),
                request.email() != null ? request.email() : user.email(),
                user.passwordHash(),
                user.createdTimestamp(),
                now);

        try {
            userRepository.update(updated);
        } catch (DuplicateKeyException exception) {
            throw new UserAlreadyExistsException(request.email());
        }

        return updated;
    }

    public void delete(String authenticatedUserId, String userId) {

        var user = get(authenticatedUserId, userId);

        if (!accountRepository.findByUserId(user.id()).isEmpty()) {
            throw new UserHasAccountsException();
        }

        userRepository.delete(user.id());
    }
}
