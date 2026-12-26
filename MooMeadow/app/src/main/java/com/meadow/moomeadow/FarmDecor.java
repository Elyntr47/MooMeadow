package com.meadow.moomeadow;

import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;

/** Shared prop placement + cow skin renderer for live game and home-screen widgets. */
final class FarmDecor {
    private FarmDecor() {}

    static void defaults(SharedPreferences p, SharedPreferences.Editor e) {
        if (!p.contains("bed1x")) {
            e.putInt("bed1x", 18).putInt("bed1y", 214).putInt("bed2x", 282).putInt("bed2y", 226);
            e.putInt("lamp1x", 52).putInt("lamp1y", 116).putInt("lamp2x", 182).putInt("lamp2y", 114).putInt("lamp3x", 308).putInt("lamp3y", 116);
            e.putInt("sak1x", 122).putInt("sak1y", 112).putInt("sak2x", 272).putInt("sak2y", 114);
        }
    }

    static void applyPreset(SharedPreferences p, int preset) {
        SharedPreferences.Editor e = p.edit();
        if (preset % 2 == 0) {
            e.putInt("bed1x", 18).putInt("bed1y", 214).putInt("bed2x", 282).putInt("bed2y", 226);
            e.putInt("lamp1x", 52).putInt("lamp1y", 116).putInt("lamp2x", 182).putInt("lamp2y", 114).putInt("lamp3x", 308).putInt("lamp3y", 116);
            e.putInt("sak1x", 122).putInt("sak1y", 112).putInt("sak2x", 272).putInt("sak2y", 114);
        } else {
            e.putInt("bed1x", 34).putInt("bed1y", 232).putInt("bed2x", 268).putInt("bed2y", 232);
            e.putInt("lamp1x", 28).putInt("lamp1y", 114).putInt("lamp2x", 178).putInt("lamp2y", 112).putInt("lamp3x", 324).putInt("lamp3y", 114);
            e.putInt("sak1x", 110).putInt("sak1y", 112).putInt("sak2x", 262).putInt("sak2y", 112);
        }
        e.apply();
    }

    static void drawAll(Canvas c, Paint paint, SharedPreferences p, int W, int H) {
        if (p.getBoolean("decor_beds", true)) {
            PixelArt.drawFlowerBed(c, paint, p.getInt("bed1x", 18), p.getInt("bed1y", 214));
            PixelArt.drawFlowerBed(c, paint, p.getInt("bed2x", 282), p.getInt("bed2y", 226));
        }
        if (p.getBoolean("decor_lamps", false)) {
            PixelArt.drawLamp(c, paint, p.getInt("lamp1x", 52), p.getInt("lamp1y", 116));
            PixelArt.drawLamp(c, paint, p.getInt("lamp2x", 182), p.getInt("lamp2y", 114));
            PixelArt.drawLamp(c, paint, p.getInt("lamp3x", 308), p.getInt("lamp3y", 116));
        }
        if (p.getBoolean("decor_sakura", false)) {
            PixelArt.drawSakura(c, paint, p.getInt("sak1x", 122), p.getInt("sak1y", 112));
            PixelArt.drawSakura(c, paint, p.getInt("sak2x", 272), p.getInt("sak2y", 114));
        }
    }

    private static Bitmap cachedCow; private static int cachedSkin = -1;
    static synchronized Bitmap renderCow(SharedPreferences p) {
        int skin = p.getInt("cow_skin", 0);
        if (cachedCow != null && cachedSkin == skin) return cachedCow;
        Bitmap b = Bitmap.createBitmap(128, 120, Bitmap.Config.ARGB_8888);
        PixelArt.drawCow(new Canvas(b), new Paint(), 1.4f, false, false, 0f, skin);
        cachedCow = b; cachedSkin = skin; return b;
    }
    static int positionSignature(SharedPreferences p) {
        return p.getInt("bed1x",0) + p.getInt("bed1y",0)*3 + p.getInt("bed2x",0)*7 + p.getInt("bed2y",0)*11
            + p.getInt("lamp1x",0)*13 + p.getInt("lamp2x",0)*17 + p.getInt("lamp3x",0)*19 + p.getInt("lamp1y",0)*23 + p.getInt("lamp3y",0)*29
            + p.getInt("sak1x",0)*31 + p.getInt("sak2x",0)*37 + p.getInt("sak1y",0)*41;
    }
}
