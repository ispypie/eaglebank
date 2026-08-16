package com.eaglebank.auth;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

@ExtendWith(MockitoExtension.class)
class JwtServiceTest {

    @Mock
    private JwtEncoder jwtEncoder;

    @Test
    void generatesJwtForUser() {
        var now = Instant.parse("2026-08-15T10:00:00Z");
        var clock = Clock.fixed(now, ZoneOffset.UTC);

        var service = new JwtService(jwtEncoder, clock);

        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(mockJwt("encoded-token"));

        var token = service.generateToken("usr-123");

        assertThat(token).isEqualTo("encoded-token");

        var captor = ArgumentCaptor.forClass(JwtEncoderParameters.class);
        verify(jwtEncoder).encode(captor.capture());

        var claims = captor.getValue().getClaims();

        assertThat(claims.getSubject()).isEqualTo("usr-123");
        assertThat(Objects.requireNonNull(claims.getIssuer()).toString()).isEqualTo("https://eagle-bank");
        assertThat(claims.getIssuedAt()).isEqualTo(now);
        assertThat(claims.getExpiresAt()).isEqualTo(now.plus(Duration.ofHours(1)));
    }

    private Jwt mockJwt(String tokenValue) {
        return new Jwt(
                tokenValue,
                Instant.now(),
                Instant.now().plusSeconds(3600),
                Map.of("alg", "RS256"),
                Map.of("sub", "usr-123"));
    }
}
