package com.meadow.moomeadow;

import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;

/** Shared prop placement + cow skin renderer for live game and home-screen widgets. */
final class FarmDecor {
    private FarmDecor() {}

    static void resetPositions(SharedPreferences.Editor e) {
        e.putInt("bed1x", 18).putInt("bed1y", 214).putInt("bed2x", 282).putInt("bed2y", 226)
                .putInt("lamp1x", 52).putInt("lamp1y", 116).putInt("lamp2x", 182).putInt("lamp2y", 114)
                .putInt("lamp3x", 308).putInt("lamp3y", 116)
                .putInt("sak1x", 122).putInt("sak1y", 112).putInt("sak2x", 272).putInt("sak2y", 114);
    }

    static void defaults(SharedPreferences p, SharedPreferences.Editor e) {
        if (!p.contains("bed1x") || !p.contains("sak2y")) {
            resetPositions(e);
            e.putInt("layout_preset", 0).apply();
        } else {
            e.apply();
        }
    }

    static void applyPreset(SharedPreferences p, int preset) {
        SharedPreferences.Editor e = p.edit();
        if (preset % 2 == 0) {
            resetPositions(e);
            e.putInt("layout_preset", 0);
        } else {
            e.putInt("bed1x", 34).putInt("bed1y", 232).putInt("bed2x", 268).putInt("bed2y", 232)
                    .putInt("lamp1x", 28).putInt("lamp1y", 114).putInt("lamp2x", 178).putInt("lamp2y", 112)
                    .putInt("lamp3x", 324).putInt("lamp3y", 114)
                    .putInt("sak1x", 110).putInt("sak1y", 112).putInt("sak2x", 262).putInt("sak2y", 112)
                    .putInt("layout_preset", 1);
        }
        e.apply();
    }

    private static int x(SharedPreferences p, String key, int fallback, int min, int max) {
        return Math.max(min, Math.min(max, p.getInt(key, fallback)));
    }
    private static int y(SharedPreferences p, String key, int fallback, int min, int max) {
        return Math.max(min, Math.min(max, p.getInt(key, fallback)));
    }

    static void drawAll(Canvas c, Paint paint, SharedPreferences p, int W, int H) {
        if (p.getBoolean("decor_beds", true)) {
            PixelArt.drawFlowerBed(c, paint, x(p, "bed1x", 18, 0, W - 58), y(p, "bed1y", 214, 150, 290));
            PixelArt.drawFlowerBed(c, paint, x(p, "bed2x", 282, 0, W - 58), y(p, "bed2y", 226, 150, 290));
        }
        if (p.getBoolean("decor_lamps", false)) {
            PixelArt.drawLamp(c, paint, x(p, "lamp1x", 52, 12, W - 14), y(p, "lamp1y", 116, 80, 255));
            PixelArt.drawLamp(c, paint, x(p, "lamp2x", 182, 12, W - 14), y(p, "lamp2y", 114, 80, 255));
            PixelArt.drawLamp(c, paint, x(p, "lamp3x", 308, 12, W - 14), y(p, "lamp3y", 116, 80, 255));
        }
        if (p.getBoolean("decor_sakura", false)) {
            PixelArt.drawSakura(c, paint, x(p, "sak1x", 122, 36, W - 38), y(p, "sak1y", 112, 84, 250));
            PixelArt.drawSakura(c, paint, x(p, "sak2x", 272, 36, W - 38), y(p, "sak2y", 114, 84, 250));
        }
    }

    private static Bitmap cachedCow;
    private static int cachedSkin = -1;
    static synchronized Bitmap renderCow(SharedPreferences p) {
        int skin = Math.max(0, Math.min(GameData.SKIN_COUNT - 1, p.getInt("cow_skin", 0)));
        if (cachedCow != null && cachedSkin == skin) return cachedCow;
        Bitmap b = Bitmap.createBitmap(128, 120, Bitmap.Config.ARGB_8888);
        PixelArt.drawCow(new Canvas(b), new Paint(), 1.4f, false, false, 0f, skin);
        cachedCow = b;
        cachedSkin = skin;
        return b;
    }

    static int positionSignature(SharedPreferences p) {
        String[] keys = {"bed1x","bed1y","bed2x","bed2y","lamp1x","lamp1y","lamp2x","lamp2y","lamp3x","lamp3y","sak1x","sak1y","sak2x","sak2y"};
        int h = 17;
        for (String k : keys) h = 31 * h + p.getInt(k, 0);
        return h;
    }
}
