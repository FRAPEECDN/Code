package com.frapee.JwtSecurityDemo.jwt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.util.ReflectionTestUtils;

import io.jsonwebtoken.Jwts;

class JwtServiceTest {

    private static final String SIGNING_KEY = Base64.getEncoder().encodeToString(new byte[64]);
    private static final String OTHER_SIGNING_KEY = Base64.getEncoder().encodeToString(new byte[] {
            1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1,
            1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1
    });

    @Test
    void generatesAndValidatesTokensForTheAuthenticatedUser() {
        JwtService service = service(SIGNING_KEY, 60_000);
        var user = User.withUsername("alice").password("unused").authorities("ROLE_USER").build();
        var authentication = new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());

        String token = service.generateJwtToken(authentication);

        assertEquals("alice", service.getUserNameFromJwtToken(token));
        assertTrue(service.validateJwtToken(token));
    }

    @Test
    void rejectsExpiredMalformedUnsignedAndForeignSignatureTokens() {
        assertFalse(service(SIGNING_KEY, -60_000).validateJwtToken(
                service(SIGNING_KEY, -60_000).generateJwtToken(authentication())));
        assertFalse(service(SIGNING_KEY, 60_000).validateJwtToken("not-a-jwt"));
        assertFalse(service(SIGNING_KEY, 60_000).validateJwtToken(
                Jwts.builder().subject("alice").compact()));
        assertFalse(service(SIGNING_KEY, 60_000).validateJwtToken(
                service(OTHER_SIGNING_KEY, 60_000).generateJwtToken(authentication())));
        assertFalse(service(SIGNING_KEY, 60_000).validateJwtToken(""));
    }

    private static JwtService service(String signingKey, long expiration) {
        JwtService service = new JwtService();
        ReflectionTestUtils.setField(service, "jwtSecret", signingKey);
        ReflectionTestUtils.setField(service, "jwtExpiration", expiration);
        return service;
    }

    private static UsernamePasswordAuthenticationToken authentication() {
        var user = User.withUsername("alice").password("unused").authorities("ROLE_USER").build();
        return new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
    }
}
