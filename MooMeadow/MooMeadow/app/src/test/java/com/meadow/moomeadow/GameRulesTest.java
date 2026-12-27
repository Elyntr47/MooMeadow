package com.meadow.moomeadow;

import org.junit.Test;
import static org.junit.Assert.*;

public class GameRulesTest {
    @Test public void harderCurveIsMonotonicAndExactAtStart() {
        int[] expected = {60, 78, 101, 132, 171, 223, 290, 376};
        for (int i = 0; i < expected.length; i++) assertEquals(expected[i], GameRules.xpNeeded(i + 1));
        int prev = 0;
        for (int level = 1; level < 80; level++) {
            int next = GameRules.xpNeeded(level);
            assertTrue(next >= prev);
            prev = next;
        }
        assertEquals(2_000_000, GameRules.xpNeeded(100000));
    }

    @Test public void comboReachesX16CleanlyAndCaps() {
        assertEquals(1, GameRules.multiplierForStreak(1));
        assertEquals(1, GameRules.multiplierForStreak(2));
        assertEquals(2, GameRules.multiplierForStreak(3));
        assertEquals(15, GameRules.multiplierForStreak(44));
        assertEquals(16, GameRules.multiplierForStreak(45));
        assertEquals(16, GameRules.multiplierForStreak(200));
        assertEquals(3, GameRules.comboStepProgress(45, 16));
        assertEquals(2, GameRules.comboStepProgress(2, 1));
        assertEquals(6, GameRules.xpForMultiplier(16));
    }

    @Test public void otaHashAndSemverValidationFailsClosed() {
        assertEquals(10300, UpdateManager.semverToCode("v1.3.0"));
        assertEquals(10202, UpdateManager.semverToCode("v1.2.2"));
        String hash = "2b648197d920ed6a68fa436a3b0cb96361e2dd1376067acdabbcb48c3d66926e";
        assertEquals(hash, UpdateManager.cleanSha("SHA256:" + hash.toUpperCase()));
        assertEquals("", UpdateManager.cleanSha("placeholder_sha256_hash_replace_with_real_hash"));
        assertEquals("", UpdateManager.cleanSha(hash + "zz"));
        assertEquals(13L, GameRules.tapPower(10, 9));
    }
}
