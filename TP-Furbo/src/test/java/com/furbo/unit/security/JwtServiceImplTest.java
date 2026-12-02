package com.furbo.unit.security;

import com.furbo.security.JwtServiceImpl;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceImplTest {

    private JwtServiceImpl jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtServiceImpl();
        ReflectionTestUtils.setField(jwtService, "secret", "mySecretKeyForTestingPurposesOnly1234567890");
        ReflectionTestUtils.setField(jwtService, "expirationMs", 3600000L);
        ReflectionTestUtils.setField(jwtService, "maxSessionMs", 28800000L);
    }

    @Test
    void generateAndValidateToken() {
        String token = jwtService.generateToken("test@furbo.com");
        assertNotNull(token);

        assertTrue(jwtService.validateToken(token));
        assertEquals("test@furbo.com", jwtService.getEmailFromToken(token));
    }

    @Test
    void validateToken_invalidToken_returnsFalse() {
        assertFalse(jwtService.validateToken("invalid.token.here"));
    }

    @Test
    void refreshToken_validToken_returnsNewToken() {
        String token = jwtService.generateToken("test@furbo.com");
        String newToken = jwtService.refreshToken(token);
        assertNotNull(newToken);
        assertTrue(jwtService.validateToken(newToken));
        assertEquals("test@furbo.com", jwtService.getEmailFromToken(newToken));
    }

    @Test
    void refreshToken_withoutSessionStart_usesIssuedAt() {
        long now = System.currentTimeMillis();
        String token = Jwts.builder()
                .setSubject("test@furbo.com")
                .setIssuedAt(new Date(now))
                .setExpiration(new Date(now + 3600000L))
                .signWith(SignatureAlgorithm.HS256, "mySecretKeyForTestingPurposesOnly1234567890")
                .compact();
        String newToken = jwtService.refreshToken(token);
        assertNotNull(newToken);
    }

    @Test
    void refreshToken_maxSessionExceeded_throwsException() {
        long now = System.currentTimeMillis();
        long oldSessionStart = now - 30000000L;
        String token = Jwts.builder()
                .setSubject("test@furbo.com")
                .setIssuedAt(new Date(oldSessionStart))
                .claim("sessionStart", oldSessionStart)
                .setExpiration(new Date(now + 3600000L))
                .signWith(SignatureAlgorithm.HS256, "mySecretKeyForTestingPurposesOnly1234567890")
                .compact();
        assertThrows(IllegalStateException.class, () -> jwtService.refreshToken(token));
    }

    @Test
    void validateToken_expiredToken_returnsFalse() {
        ReflectionTestUtils.setField(jwtService, "expirationMs", -1000L);
        String token = jwtService.generateToken("test@furbo.com");
        assertFalse(jwtService.validateToken(token));
    }

    @Test
    void validateToken_invalidSignature_returnsFalse() {
        String tokenSignedElsewhere = Jwts.builder()
                .setSubject("test@furbo.com")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 3600000L))
                .signWith(SignatureAlgorithm.HS256, "wrongSecretKeyForTestingPurposesOnly1234567899")
                .compact();
        assertFalse(jwtService.validateToken(tokenSignedElsewhere));
    }

    @Test
    void validateToken_malformedToken_returnsFalse() {
        assertFalse(jwtService.validateToken("header.payload.signature"));
        assertFalse(jwtService.validateToken("notatoken"));
    }

    @Test
    void validateToken_emptyOrNull_returnsFalse() {
        assertFalse(jwtService.validateToken(null));
        assertFalse(jwtService.validateToken(""));
    }

    @Test
    void validateToken_unsupportedJwtException_returnsFalse() {
        // Plaintext JWT (2 parts) or similar that throws UnsupportedJwtException in jjwt
        assertFalse(jwtService.validateToken("eyJhbGciOiJub25lIn0.eyJzdWIiOiJ0ZXN0In0."));
    }

    @Test
    void validateToken_genericException_returnsFalse() {
        // Passing something that causes a generic runtime exception during parse if possible,
        // or testing validateToken with an extreme input
        assertFalse(jwtService.validateToken("a.b.c.d"));
    }

    @Test
    void getClaims_returnsClaims() {
        String token = jwtService.generateToken("test@furbo.com");
        assertNotNull(jwtService.getClaims(token));
        assertEquals("test@furbo.com", jwtService.getClaims(token).getSubject());
    }
}
