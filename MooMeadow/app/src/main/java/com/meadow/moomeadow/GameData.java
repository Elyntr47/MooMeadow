package com.meadow.moomeadow;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Locale;

/** Shared progression, skin, decor and placement schema used by the game and all 10 widgets. */
final class GameData {
    static final String PREFS = "moo_meadow_prefs";
    static final int SKIN_COUNT = 7;
    private GameData() {}

    static int defaultLangTr() { return Locale.getDefault().getLanguage().equals("tr") ? 1 : 0; }
    static boolean langTr(SharedPreferences p) { return p.getInt("lang_tr", defaultLangTr()) == 1; }

    // Steep exponential curve: 60, 78, 101, 131, 171, 222, 289, 375, ... (grinding + combos matter).
    static int xpNeeded(int level) {
        double v = 60.0 * Math.pow(1.30, Math.max(0, level - 1));
        return (int)Math.min(2_000_000L, Math.round(v));
    }
    static long powerCost(int powerLevel) { return 35L + powerLevel * 40L + (long)powerLevel * powerLevel * 6L; }

    static int minLevelForTheme(int theme) { return new int[]{1, 6, 8, 10}[Math.max(0, Math.min(3, theme))]; }
    static int minLevelForBarn(int barn) { return new int[]{1, 1, 5}[Math.max(0, Math.min(2, barn))]; }
    static int minLevelForBlossom() { return 3; }

    static int[] skinLevels() { return new int[]{1, 1, 3, 6, 8, 10, 12}; }
    static long[] skinScores() { return new long[]{0, 0, 250, 1200, 3000, 7000, 18000}; }
    static boolean skinUnlocked(SharedPreferences p, int skin) {
        int s = Math.max(0, Math.min(SKIN_COUNT - 1, skin));
        int lv = p.getInt("level", 1); long best = p.getLong("high_score", p.getLong("score", 0L));
        return lv >= skinLevels()[s] || best >= skinScores()[s];
    }
    static String skinUnlockLabel(int skin, boolean tr) {
        if (skin <= 1) return tr ? "ÜCRETSİZ" : "FREE";
        return "LV" + skinLevels()[skin] + " / " + skinScores()[skin] + (tr ? " SKOR" : " PTS");
    }

    static long addReward(SharedPreferences p, long points) { return addReward(p, points, 2); }
    static long addReward(SharedPreferences p, long points, int xpGain) {
        long score = p.getLong("score", 0L) + points;
        long best = Math.max(p.getLong("high_score", 0L), score);
        long coins = p.getLong("coins", 0L) + points;
        int level = p.getInt("level", 1), oldLevel = level;
        int xp = p.getInt("xp", 0) + Math.max(1, xpGain);
        boolean grew = false;
        while (xp >= xpNeeded(level)) { xp -= xpNeeded(level); level++; grew = true; }
        SharedPreferences.Editor e = p.edit().putLong("score", score).putLong("high_score", best)
                .putLong("coins", coins).putInt("level", level).putInt("xp", xp);
        if (grew) checkAutoSwitchNew(oldLevel, level, e);
        e.apply();
        return level;
    }

    static void checkAutoSwitchNew(int oldLevel, int newLevel, SharedPreferences.Editor e) {
        if (newLevel > oldLevel) {
            if (oldLevel < 3 && newLevel >= 3) e.putBoolean("decor_sakura", true);
            if (oldLevel < 5 && newLevel >= 5) e.putInt("barn_variant", 2);
            if (oldLevel < 6 && newLevel >= 6) e.putInt("theme", 1);
            if (oldLevel < 8 && newLevel >= 8) e.putInt("theme", 2);
            if (oldLevel < 10 && newLevel >= 10) e.putInt("theme", 3);
        }
    }

    static int decorSignature(SharedPreferences p) {
        int sig = p.getInt("theme", 0) * 100000 + p.getInt("barn_variant", 0) * 10000;
        if (p.getBoolean("decor_picket", false)) sig += 1000;
        if (p.getBoolean("decor_beds", true)) sig += 100;
        if (p.getBoolean("decor_lamps", false)) sig += 10;
        if (p.getBoolean("decor_sakura", false)) sig += 1;
        return sig;
    }

    static void resetProgress(SharedPreferences p) {
        int lang = p.getInt("lang_tr", defaultLangTr());
        p.edit().clear().putInt("lang_tr", lang).putInt("level", 1).apply();
    }
}
