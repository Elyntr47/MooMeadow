package com.meadow.moomeadow;

import android.content.SharedPreferences;
import java.util.Locale;

/** Shared progression, skin, decor and placement schema used by the game and all 10 widgets. */
final class GameData {
    static final String PREFS = "moo_meadow_prefs";
    static final int SKIN_COUNT = 7;
    static final int THEME_COUNT = 8;
    private GameData() {}

    static int defaultLangTr() { return Locale.getDefault().getLanguage().equals("tr") ? 1 : 0; }
    static boolean langTr(SharedPreferences p) { return p.getInt("lang_tr", defaultLangTr()) == 1; }

    static int xpNeeded(int level) { return GameRules.xpNeeded(level); }
    static long powerCost(int powerLevel) { return GameRules.powerCost(powerLevel); }

    static int minLevelForTheme(int theme) {
        return new int[]{1, 1, 1, 2, 4, 6, 8, 10}[Math.max(0, Math.min(THEME_COUNT - 1, theme))];
    }
    static String themeName(int theme, boolean tr) {
        String[] en = {"Meadow", "Sunset Coast", "Starry Night", "Sakura Garden", "Golden Autumn", "Frost Valley", "Lavender Hills", "Enchanted Glade"};
        String[] tur = {"Çayır", "Gün Batımı Sahili", "Yıldızlı Gece", "Sakura Bahçesi", "Altın Sonbahar", "Buzlu Kış", "Lavanta Yaylası", "Büyülü Orman"};
        return (tr ? tur : en)[Math.max(0, Math.min(THEME_COUNT - 1, theme))];
    }
    static int minLevelForBarn(int barn) { return new int[]{1, 1, 5}[Math.max(0, Math.min(2, barn))]; }
    static int minLevelForBlossom() { return 3; }

    static int[] skinLevels() { return new int[]{1, 1, 3, 6, 8, 10, 12}; }
    static long[] skinScores() { return new long[]{0, 0, 250, 1200, 3000, 7000, 18000}; }
    static boolean skinUnlocked(SharedPreferences p, int skin) {
        int s = Math.max(0, Math.min(SKIN_COUNT - 1, skin));
        int lv = p.getInt("level", 1);
        long best = Math.max(p.getLong("high_score", 0L), p.getLong("score", 0L));
        return lv >= skinLevels()[s] || best >= skinScores()[s];
    }
    static String skinUnlockLabel(int skin, boolean tr) {
        int s = Math.max(0, Math.min(SKIN_COUNT - 1, skin));
        if (s <= 1) return tr ? "ÜCRETSİZ" : "FREE";
        return "LV" + skinLevels()[s] + " / " + skinScores()[s] + (tr ? " SKOR" : " PTS");
    }

    static long addReward(SharedPreferences p, long points) { return addReward(p, points, 2); }
    static long addReward(SharedPreferences p, long points, int xpGain) {
        synchronized (p) {
            long safePoints = Math.max(0L, points);
            long score = p.getLong("score", 0L) + safePoints;
            long best = Math.max(p.getLong("high_score", 0L), score);
            long coins = p.getLong("coins", 0L) + safePoints;
            int level = Math.max(1, p.getInt("level", 1)), oldLevel = level;
            int xp = Math.max(0, p.getInt("xp", 0)) + Math.max(1, xpGain);
            boolean grew = false;
            while (xp >= xpNeeded(level) && level < 100000) {
                xp -= xpNeeded(level);
                level++;
                grew = true;
            }
            SharedPreferences.Editor e = p.edit().putLong("score", score).putLong("high_score", best)
                    .putLong("coins", coins).putInt("level", level).putInt("xp", xp);
            if (grew) checkAutoSwitchNew(oldLevel, level, e);
            e.apply();
            return level;
        }
    }

    static void checkAutoSwitchNew(int oldLevel, int newLevel, SharedPreferences.Editor e) {
        if (newLevel > oldLevel) {
            if (oldLevel < 2 && newLevel >= 2) e.putInt("theme", 3);
            if (oldLevel < 3 && newLevel >= 3) e.putBoolean("decor_sakura", true);
            if (oldLevel < 4 && newLevel >= 4) e.putInt("theme", 4);
            if (oldLevel < 5 && newLevel >= 5) e.putInt("barn_variant", 2);
            if (oldLevel < 6 && newLevel >= 6) e.putInt("theme", 5);
            if (oldLevel < 8 && newLevel >= 8) e.putInt("theme", 6);
            if (oldLevel < 10 && newLevel >= 10) e.putInt("theme", 7);
        }
    }

    static int backgroundSignature(SharedPreferences p) {
        return (p.getInt("theme", 0) * 31 + p.getInt("barn_variant", 0)) * 31 + (p.getBoolean("decor_picket", false) ? 1 : 0);
    }

    static int decorSignature(SharedPreferences p) {
        int sig = backgroundSignature(p);
        sig = sig * 31 + (p.getBoolean("decor_beds", true) ? 1 : 0);
        sig = sig * 31 + (p.getBoolean("decor_lamps", false) ? 1 : 0);
        sig = sig * 31 + (p.getBoolean("decor_sakura", false) ? 1 : 0);
        return sig;
    }

    /** Resets earned progress and farm layout while preserving sound, haptic, language and OTA preferences. */
    static void resetProgress(SharedPreferences p) {
        SharedPreferences.Editor e = p.edit()
                .putLong("score", 0L).putLong("high_score", 0L).putLong("coins", 0L)
                .putInt("level", 1).putInt("xp", 0).putInt("power_level", 0)
                .putInt("theme", 0).putInt("barn_variant", 0).putInt("cow_skin", 0)
                .putBoolean("decor_picket", false).putBoolean("decor_beds", true)
                .putBoolean("decor_lamps", false).putBoolean("decor_sakura", false)
                .putInt("layout_preset", 0);
        FarmDecor.resetPositions(e);
        e.apply();
    }
}
