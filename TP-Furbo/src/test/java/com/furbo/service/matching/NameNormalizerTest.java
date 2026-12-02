package com.furbo.service.matching;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class NameNormalizerTest {

    @Test
    void testNormalizeName() {
        assertEquals("ronald araujo", NameNormalizer.normalizeName("Ronald Araújo"));
        assertEquals("mateo kovacic", NameNormalizer.normalizeName("Mateo Kovačić"));
        assertEquals("josko gvardiol", NameNormalizer.normalizeName("Joško Gvardiol"));
        assertEquals("jeremy jacquet", NameNormalizer.normalizeName("Jérémy Jacquet"));
        assertEquals("wataru endo", NameNormalizer.normalizeName("Wataru Endō"));
        assertEquals("o reilly", NameNormalizer.normalizeName("O'Reilly"));
        assertEquals("sonni lambie", NameNormalizer.normalizeName("Sonni-Lambie"));
        assertEquals("o", NameNormalizer.normalizeName("ø"));
        assertEquals("l", NameNormalizer.normalizeName("ł"));
        assertEquals("ss", NameNormalizer.normalizeName("ß"));
        assertEquals("", NameNormalizer.normalizeName(null));
    }

    @Test
    void testTokens() {
        assertEquals(2, NameNormalizer.tokens("Lionel Messi").size());
        assertTrue(NameNormalizer.tokens(null).isEmpty());
    }

    @Test
    void testNormalizeTeam() {
        assertEquals("barcelona", NameNormalizer.normalizeTeam("FC Barcelona"));
        assertEquals("real madrid", NameNormalizer.normalizeTeam("Real Madrid CF"));
        assertEquals("arsenal", NameNormalizer.normalizeTeam("Arsenal AFC"));
    }

    @Test
    void testMapPosition() {
        assertEquals("GK", NameNormalizer.mapPosition("Goalkeeper", true));
        assertEquals("DF", NameNormalizer.mapPosition("Defender", true));
        assertEquals("MF", NameNormalizer.mapPosition("Midfielder", true));
        assertEquals("FW", NameNormalizer.mapPosition("Forward", true));
        assertNull(NameNormalizer.mapPosition("Unknown", true));

        assertEquals("GK", NameNormalizer.mapPosition("Goalkeeper", false));
        assertEquals("DF", NameNormalizer.mapPosition("Defence", false));
        assertEquals("MF", NameNormalizer.mapPosition("Midfield", false));
        assertEquals("FW", NameNormalizer.mapPosition("Offence", false));
        assertNull(NameNormalizer.mapPosition("Unknown", false));
        assertNull(NameNormalizer.mapPosition(null, true));
    }

    @Test
    void testJaroWinkler() {
        assertEquals(1.0, NameNormalizer.jaroWinkler("test", "test"));
        assertEquals(0.0, NameNormalizer.jaroWinkler("", "test"));
        assertEquals(0.0, NameNormalizer.jaroWinkler("abc", "xyz"));
        assertTrue(NameNormalizer.jaroWinkler("martha", "marhta") > 0.9);
    }
}
