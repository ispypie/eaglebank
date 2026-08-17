package com.eaglebank.auth;

import com.eaglebank.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationService {
    private static final Logger log = LoggerFactory.getLogger(AuthenticationService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthenticationService(
            UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public String authenticate(String email, String password) {
        var user = userRepository.findByEmail(email).orElseThrow(() -> {
            log.atWarn().log("Authentication failed");
            return new InvalidCredentialsException();
        });

        if (!passwordEncoder.matches(password, user.passwordHash())) {
            log.atWarn().log("Authentication failed");
            throw new InvalidCredentialsException();
        }

        log.atInfo().addKeyValue("userId", user.id()).log("Authentication succeeded");
        return jwtService.generateToken(user.id());
    }
}
