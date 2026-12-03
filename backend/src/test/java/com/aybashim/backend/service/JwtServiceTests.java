package com.aybashim.backend.service;

import com.aybashim.backend.model.AppUser;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTests {

    private JwtService service(String secret) {
        JwtService jwt = new JwtService();
        ReflectionTestUtils.setField(jwt, "secret", secret);
        ReflectionTestUtils.setField(jwt, "expirationHours", 24L);
        jwt.checkSecret();
        return jwt;
    }

    private AppUser user() {
        AppUser user = new AppUser();
        user.setId(7L);
        user.setEmail("a@example.com");
        return user;
    }

    @Test
    void roundTripsTheUserId() {
        JwtService jwt = service("a-long-enough-secret-for-hmac-sha256-tests");
        assertThat(jwt.validateAndGetUserId(jwt.generate(user()))).isEqualTo(7L);
    }

    @Test
    void rejectsATamperedPayload() {
        JwtService jwt = service("a-long-enough-secret-for-hmac-sha256-tests");
        String[] parts = jwt.generate(user()).split("\\.");
        String forged = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":1,\"exp\":99999999999}".getBytes(StandardCharsets.UTF_8));
        assertThat(jwt.validateAndGetUserId(parts[0] + "." + forged + "." + parts[2])).isNull();
    }

    @Test
    void placeholderSecretIsReplacedSoItsTokensCannotBeForged() {
        JwtService jwt = service(JwtService.PLACEHOLDER_SECRET);
        assertThat(ReflectionTestUtils.getField(jwt, "secret")).isNotEqualTo(JwtService.PLACEHOLDER_SECRET);

        // A token signed with the public placeholder must not be accepted.
        JwtService attacker = new JwtService();
        ReflectionTestUtils.setField(attacker, "secret", JwtService.PLACEHOLDER_SECRET);
        ReflectionTestUtils.setField(attacker, "expirationHours", 24L);
        assertThat(jwt.validateAndGetUserId(attacker.generate(user()))).isNull();
    }
}
