package com.furbo.unit.security;

import com.furbo.security.BCryptPasswordHasher;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BCryptPasswordHasherTest {

    private final BCryptPasswordHasher hasher = new BCryptPasswordHasher();

    @Test
    void hashAndVerifyPassword() {
        String raw = "mySecurePassword";
        String hashed = hasher.hash(raw);

        assertNotNull(hashed);
        assertTrue(hasher.verify(raw, hashed));
        assertFalse(hasher.verify("wrongPassword", hashed));
    }
}
