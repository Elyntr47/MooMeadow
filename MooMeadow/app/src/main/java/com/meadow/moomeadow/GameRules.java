package com.meadow.moomeadow;

/** Pure progression and combo rules, kept independent from Android for deterministic tests. */
final class GameRules {
    static final int MAX_COMBO = 16;

    private GameRules() {}

    static int xpNeeded(int level) {
        double value = 60.0 * Math.pow(1.30, Math.max(0, level - 1));
        return (int) Math.min(2_000_000L, Math.round(value));
    }

    static long tapPower(int powerLevel, int level) {
        return 1L + Math.max(0, powerLevel) + Math.max(0, level - 1) / 4L;
    }

    static long powerCost(int powerLevel) {
        long p = Math.max(0, powerLevel);
        return 35L + p * 40L + p * p * 6L;
    }

    /** Seconds between taps before the combo chain expires. */
    static float comboWindow(int level) {
        return 0.95f + Math.min(0.35f, Math.max(0, level - 1) * 0.02f);
    }

    /** x1 for streaks 1-2, then +1 multiplier every 3 consecutive taps, capped at x16 (streak 45). */
    static int multiplierForStreak(int streak) {
        if (streak <= 2) return 1;
        return Math.min(MAX_COMBO, 1 + streak / 3);
    }

    /** Filled pips toward the next multiplier step (all three pips at max combo). */
    static int comboStepProgress(int streak, int multiplier) {
        if (multiplier >= MAX_COMBO) return 3;
        return Math.max(0, streak) % 3;
    }

    static int xpForMultiplier(int multiplier) {
        return 1 + Math.min(5, Math.max(0, multiplier - 1) / 3);
    }
}
