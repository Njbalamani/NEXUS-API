package com.nexusapi.platform.security;

import com.nexusapi.persistence.entity.Organization;
import com.nexusapi.persistence.entity.UserAccount;
import com.nexusapi.platform.config.JwtConfig;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtTokenServiceTest {
    private final JwtConfig config = new JwtConfig();
    private final SecretKey key = config.jwtSecretKey("integration-test-secret-with-at-least-32-bytes");
    private final JwtTokenService service = new JwtTokenService(config.jwtEncoder(key), config.jwtDecoder(key), "NEXUSAPI", 15, 7);

    @Test
    void generatesAccessTokenClaims() {
        Organization organization = new Organization();
        organization.setId(UUID.randomUUID());
        UserAccount user = new UserAccount();
        user.setId(UUID.randomUUID());
        user.setEmail("dev@example.com");
        user.setOrganization(organization);
        user.setRole(com.nexusapi.common.enums.Role.DEVELOPER);

        String token = service.generateAccessToken(user);
        var jwt = service.decode(token);

        assertEquals("dev@example.com", jwt.getSubject());
        assertEquals(user.getId().toString(), jwt.getClaimAsString("uid"));
        assertEquals(organization.getId().toString(), jwt.getClaimAsString("org"));
        assertFalse(service.isRefreshToken(jwt));
        assertTrue(service.principal(jwt).roles().contains("ROLE_DEVELOPER"));
    }

    @Test
    void identifiesRefreshToken() {
        Organization organization = new Organization();
        organization.setId(UUID.randomUUID());
        UserAccount user = new UserAccount();
        user.setId(UUID.randomUUID());
        user.setEmail("dev@example.com");
        user.setOrganization(organization);
        assertTrue(service.isRefreshToken(service.decode(service.generateRefreshToken(user))));
    }
}
