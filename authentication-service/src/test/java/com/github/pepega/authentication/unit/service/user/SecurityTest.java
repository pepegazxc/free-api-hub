package com.github.pepega.authentication.unit.service.user;

import com.github.pepega.authentication.security.service.HashService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;


import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
public class SecurityTest {

    private final HashService hashService = new HashService("Jefe");

    private static final String RFC_4231_TC2 =
            "5bdcc146bf60754e6a042426089575c75a003f089d2739839dec58b964ec3843";

    private String hashAsString(String value) {
        return new String(hashService.hash(value), StandardCharsets.US_ASCII);
    }

    @Test
    void hash_matchesRfc4231Vector() {
        assertEquals(RFC_4231_TC2, hashAsString("what do ya want for nothing?"));
    }

    @Test
    void hash_differentInputsGiveDifferentHashes() {
        assertNotEquals(hashService.hash("a@x.com"), hashService.hash("b@x.com"));
    }

    @Test
    void hash_differentKeysGiveDifferentHashes() {
        assertNotEquals(
                hashService.hash("a@x.com"),
                new HashService("other").hash("a@x.com"));
    }
}

