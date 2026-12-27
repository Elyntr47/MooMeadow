package com.meadow.moomeadow;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import java.util.Random;

/** Original procedural pixel art for 8 distinct maps and a super-cute plush cow. */
final class PixelArt {
    private PixelArt() {}

    static void rect(Canvas c, Paint p, int x, int y, int w, int h, int color) {
        p.setColor(color);
        c.drawRect(x, y, x + w, y + h, p);
    }

    private static void urect(Canvas c, Paint p, int x, int y, int w, int h, int color) {
        rect(c, p, x * 2, y * 2, w * 2, h * 2, color);
    }

    private static final RectF TMP_RECT = new RectF();
    private static final int[][] LEGS = {{13, 41}, {22, 43}, {37, 43}, {46, 41}};

    private static void oval(Canvas c, Paint p, float l, float t, float r, float b, int color) {
        p.setColor(color);
        TMP_RECT.left = l; TMP_RECT.top = t; TMP_RECT.right = r; TMP_RECT.bottom = b;
        c.drawOval(TMP_RECT, p);
    }

    static void drawBaseBackground(Canvas c, Paint p, int W, int H, int theme, int barnVariant, boolean picket) {
        int t = Math.max(0, Math.min(GameData.THEME_COUNT - 1, theme));
        switch (t) {
            case 1: drawSunsetCoast(c, p, W, H, barnVariant, picket); break;
            case 2: drawStarryNight(c, p, W, H, barnVariant, picket); break;
            case 3: drawSakuraGarden(c, p, W, H, barnVariant, picket); break;
            case 4: drawGoldenAutumn(c, p, W, H, barnVariant, picket); break;
            case 5: drawFrostValley(c, p, W, H, barnVariant, picket); break;
            case 6: drawLavenderHills(c, p, W, H, barnVariant, picket); break;
            case 7: drawEnchantedGlade(c, p, W, H, barnVariant, picket); break;
            default: drawMeadow(c, p, W, H, barnVariant, picket); break;
        }
    }

    // ---------------- Map 0: Classic Morning Meadow ----------------
    private static void drawMeadow(Canvas c, Paint p, int W, int H, int barnVariant, boolean picket) {
        Random rng = new Random(1847L);
        int ground = 0xff58a743, grassDark = 0xff439237, grassLight = 0xff70bc52;
        rect(c, p, 0, 0, W, 50, 0xffbce4f5);
        rect(c, p, 0, 34, W, 20, 0xffd7f0df);
        cloud(c, p, 22, 10, 0xfff7fbf2); cloud(c, p, 236, 8, 0xfff7fbf2); cloud(c, p, 152, 20, 0xffeef8e9);
        oval(c, p, -30, 24, 185, 92, 0xff79be57);
        oval(c, p, 110, 22, 390, 96, 0xff6db34c);
        rect(c, p, 0, 55, W, H - 55, ground);

        int[] tx = {8, 48, 102, 136, 204, 236, 286, 332};
        for (int x : tx) drawTree(c, p, x, 42 + (x % 3) * 5, 0.72f, rng, 0xff2f742f, 0xff3f8f3a, 0xff54a645, 0xff6cbe52);
        drawBarn(c, p, 20, 82, barnVariant, false);
        if (picket) drawPicketFence(c, p, 0, W, 142); else drawFence(c, p, 0, W, 142);
        drawTree(c, p, -14, 152, 1.12f, rng, 0xff2f742f, 0xff3f8f3a, 0xff54a645, 0xff6cbe52);
        drawTree(c, p, 332, 146, 1.1f, rng, 0xff2f742f, 0xff3f8f3a, 0xff54a645, 0xff6cbe52);
        drawTree(c, p, 302, 116, 0.78f, rng, 0xff2f742f, 0xff3f8f3a, 0xff54a645, 0xff6cbe52);

        for (int i = 0; i < 18; i++) {
            int py = 154 + i * 5;
            int px = 58 + (int) (i * 2.1f) + (int) (Math.sin(i * 0.7f) * 4);
            rect(c, p, px - (i / 5), py, 15 + i / 2, 4, i % 2 == 0 ? 0xffc6b46b : 0xffbda75f);
        }
        scatterGrass(c, p, W, H, rng, ground, grassDark, grassLight, 290);
        drawGarden(c, p, W - 112, H - 146);
        drawHayBale(c, p, 14, H - 112); drawHayBale(c, p, 42, H - 96);
        drawSignpost(c, p, W - 56, 196);
        scatterFlowers(c, p, W, H, rng, new int[]{0xfffff6d8, 0xffffd84d, 0xffff8fa3, 0xff83b8ff}, 125);
        mushroom(c, p, 19, 236, 0xffd94b3d); mushroom(c, p, 29, 241, 0xffd94b3d); mushroom(c, p, W - 24, 232, 0xffd94b3d);
    }

    // ---------------- Map 1: Sunset Coast (Gün Batımı Sahili) ----------------
    private static void drawSunsetCoast(Canvas c, Paint p, int W, int H, int barnVariant, boolean picket) {
        Random rng = new Random(2024L);
        rect(c, p, 0, 0, W, 24, 0xff5c3b6f);
        rect(c, p, 0, 24, W, 18, 0xffb34e6f);
        rect(c, p, 0, 42, W, 18, 0xffef7e56);
        rect(c, p, 0, 60, W, 18, 0xffffbe66);
        // Glowing setting sun
        oval(c, p, W / 2f - 46, 34, W / 2f + 46, 108, 0x55ffd27d);
        oval(c, p, W / 2f - 26, 44, W / 2f + 26, 94, 0xffffe599);
        oval(c, p, W / 2f - 18, 50, W / 2f + 18, 86, 0xfffff8dc);
        cloud(c, p, 18, 16, 0xfff5b2a0); cloud(c, p, 250, 22, 0xffffc4a8);

        // Sparkling sunset ocean band
        rect(c, p, 0, 74, W, 42, 0xff28769c);
        rect(c, p, 0, 74, W, 10, 0xff3b93b8);
        for (int i = 0; i < 40; i++) {
            int wx = rng.nextInt(W - 14), wy = 78 + rng.nextInt(32);
            rect(c, p, wx, wy, 6 + rng.nextInt(10), 2, Math.abs(wx - W / 2) < 60 ? 0xffffd88a : 0xff62b6d9);
        }
        // Soft sandy shoreline + warm coastal meadow
        rect(c, p, 0, 114, W, 38, 0xffebcf8e);
        rect(c, p, 0, 114, W, 4, 0xfffdf6e3); // foam line
        rect(c, p, 0, 148, W, H - 148, 0xff81b552);
        oval(c, p, -30, 134, 210, 220, 0xffe6c781);
        oval(c, p, 160, 136, 400, 198, 0xffe1bf78);

        drawBarn(c, p, 18, 76, barnVariant == 0 ? 1 : barnVariant, false);
        if (picket) drawPicketFence(c, p, 0, W, 148); else drawFence(c, p, 0, W, 148);
        drawPalm(c, p, 314, 152, 1.0f);
        drawPalm(c, p, 286, 138, 0.72f);
        drawPalm(c, p, 10, 164, 0.85f);

        scatterGrass(c, p, W, H, rng, 0xff81b552, 0xff65963c, 0xff9bcc66, 220);
        // Coastal sand ripples & shells
        for (int i = 0; i < 24; i++) rect(c, p, 10 + rng.nextInt(W - 20), 122 + rng.nextInt(24), 4, 2, 0xffd1af69);
        for (int i = 0; i < 10; i++) {
            int sx = 20 + rng.nextInt(W - 40), sy = 122 + rng.nextInt(28);
            rect(c, p, sx, sy, 4, 3, i % 2 == 0 ? 0xfffff1e6 : 0xffffa6a6);
        }
        drawHayBale(c, p, 18, H - 108);
        scatterFlowers(c, p, W, H, rng, new int[]{0xffff7f6e, 0xffffd84d, 0xfffff2d9, 0xffff9ebb}, 115);
    }

    // ---------------- Map 2: Starry Night (Yıldızlı Gece) ----------------
    private static void drawStarryNight(Canvas c, Paint p, int W, int H, int barnVariant, boolean picket) {
        Random rng = new Random(3301L);
        rect(c, p, 0, 0, W, 38, 0xff0d1329);
        rect(c, p, 0, 38, W, 42, 0xff162140);
        rect(c, p, 0, 80, W, 30, 0xff1e2d52);
        // Twinkling stars
        for (int i = 0; i < 65; i++) {
            int sx = rng.nextInt(W), sy = 4 + rng.nextInt(76);
            int sz = rng.nextInt(6) == 0 ? 2 : 1;
            rect(c, p, sx, sy, sz, sz, rng.nextInt(3) == 0 ? 0xfffff0b3 : 0xffdceaff);
        }
        // Crescent moon
        oval(c, p, 248, 12, 302, 66, 0x44d8e8ff);
        oval(c, p, 258, 22, 292, 56, 0xfff5f0d8);
        oval(c, p, 267, 19, 299, 51, 0xff121a35);

        // Distant mountain ridge
        int[] peaks = {0, 70, 145, 225, 305, 360};
        for (int i = 0; i < peaks.length - 1; i++) {
            drawPeak(c, p, peaks[i], peaks[i + 1], 110, 48 + (i % 2) * 18, 0xff1c2942, 0xff2b3f63);
        }
        // Dark indigo meadow
        int ground = 0xff1f3c3a;
        rect(c, p, 0, 108, W, H - 108, ground);
        // Moonlit mirror pond
        oval(c, p, 208, 152, 344, 212, 0xff182e4d);
        oval(c, p, 216, 156, 336, 206, 0xff264a73);
        rect(c, p, 258, 170, 26, 2, 0xffcfe6ff);
        rect(c, p, 248, 180, 44, 2, 0x99cfe6ff);

        drawBarn(c, p, 20, 82, barnVariant, true);
        if (picket) drawPicketFence(c, p, 0, W, 142); else drawFence(c, p, 0, W, 142);
        drawPine(c, p, 326, 122, 1.0f, 0xff12292d, 0xff1e4245, 0x00000000);
        drawPine(c, p, -4, 134, 1.08f, 0xff12292d, 0xff1e4245, 0x00000000);
        drawPine(c, p, 146, 86, 0.65f, 0xff152c36, 0xff23474d, 0x00000000);

        scatterGrass(c, p, W, H, rng, ground, 0xff162e2d, 0xff2f5954, 260);
        scatterFlowers(c, p, W, H, rng, new int[]{0xff9ed8ff, 0xffd0bfff, 0xffffe599, 0xffeef7ff}, 110);
        // Cozy garden & hay under moonlight
        drawHayBale(c, p, 14, H - 112);
    }

    // ---------------- Map 3: Sakura Garden (Sakura Bahçesi) ----------------
    private static void drawSakuraGarden(Canvas c, Paint p, int W, int H, int barnVariant, boolean picket) {
        Random rng = new Random(4411L);
        rect(c, p, 0, 0, W, 38, 0xffffd8e4);
        rect(c, p, 0, 38, W, 34, 0xffffebf0);
        cloud(c, p, 28, 12, 0xffffffff); cloud(c, p, 240, 14, 0xfffff4f7);
        // Soft distant snow-capped peak
        drawPeak(c, p, 110, 290, 108, 34, 0xff7887ab, 0xffc8d1e6);
        oval(c, p, 178, 34, 222, 62, 0xffffffff);
        oval(c, p, -20, 62, 180, 122, 0xff80c26b);
        oval(c, p, 130, 58, 390, 122, 0xff72b55e);

        int ground = 0xff6cb85b;
        rect(c, p, 0, 96, W, H - 96, ground);
        drawBarn(c, p, 20, 82, barnVariant, false);
        if (picket) drawPicketFence(c, p, 0, W, 142); else drawFence(c, p, 0, W, 142);

        drawSakura(c, p, 296, 126);
        drawSakura(c, p, 336, 152);
        drawSakura(c, p, 12, 162);
        drawSakura(c, p, 162, 92);

        // Stone zen stepping path
        for (int i = 0; i < 12; i++) {
            int sx = 72 + i * 8 + (int) (Math.sin(i * 0.9f) * 6);
            int sy = 156 + i * 10;
            oval(c, p, sx, sy, sx + 22, sy + 9, 0xff9fa6ad);
            oval(c, p, sx + 2, sy + 1, sx + 18, sy + 6, 0xffc6ccd4);
        }
        drawStoneLantern(c, p, 260, 174);
        drawStoneLantern(c, p, 64, 212);

        scatterGrass(c, p, W, H, rng, ground, 0xff529a44, 0xff85cc6c, 260);
        // Thick carpet of fallen pink petals
        for (int i = 0; i < 140; i++) {
            int px = 4 + rng.nextInt(W - 8), py = 148 + rng.nextInt(H - 160);
            rect(c, p, px, py, 3, 2, rng.nextInt(2) == 0 ? 0xffffc2d6 : 0xffffe3ec);
        }
        scatterFlowers(c, p, W, H, rng, new int[]{0xffffa6c1, 0xffffffff, 0xffffd1dc, 0xffffe58f}, 85);
    }

    // ---------------- Map 4: Golden Autumn (Altın Sonbahar) ----------------
    private static void drawGoldenAutumn(Canvas c, Paint p, int W, int H, int barnVariant, boolean picket) {
        Random rng = new Random(5502L);
        rect(c, p, 0, 0, W, 34, 0xffa6d0e3);
        rect(c, p, 0, 34, W, 28, 0xfff5d7b0);
        cloud(c, p, 24, 10, 0xfffff2dc); cloud(c, p, 224, 14, 0xffffebd1);
        oval(c, p, -30, 32, 190, 102, 0xffb88c3b);
        oval(c, p, 110, 30, 390, 106, 0xffa67930);
        int ground = 0xff9ea843;
        rect(c, p, 0, 62, W, H - 62, ground);

        int[] tx = {8, 56, 116, 162, 224, 280, 330};
        for (int i = 0; i < tx.length; i++) {
            int c0 = i % 2 == 0 ? 0xff96311d : 0xffb85a1c;
            int c1 = i % 2 == 0 ? 0xffcc4c29 : 0xffe08424;
            int c2 = i % 2 == 0 ? 0xffeb7a34 : 0xfff5b038;
            drawTree(c, p, tx[i], 44 + (i % 3) * 6, 0.78f, rng, c0, c1, c2, 0xffffd466);
        }
        drawBarn(c, p, 20, 82, barnVariant, false);
        if (picket) drawPicketFence(c, p, 0, W, 142); else drawFence(c, p, 0, W, 142);
        drawTree(c, p, -14, 152, 1.1f, rng, 0xff96311d, 0xffcc4c29, 0xffe87a2c, 0xffffcb5c);
        drawTree(c, p, 330, 144, 1.08f, rng, 0xffa85218, 0xffde7c26, 0xfff2a833, 0xffffdf75);

        scatterGrass(c, p, W, H, rng, ground, 0xff818a33, 0xffb9c255, 250);
        drawHayBale(c, p, 14, H - 112); drawHayBale(c, p, 42, H - 96);
        // Cute pumpkin patch
        drawPumpkin(c, p, W - 92, H - 118); drawPumpkin(c, p, W - 64, H - 108); drawPumpkin(c, p, W - 36, H - 122);
        drawPumpkin(c, p, W - 78, H - 92); drawPumpkin(c, p, W - 44, H - 88);
        for (int i = 0; i < 120; i++) {
            int lx = 4 + rng.nextInt(W - 8), ly = 148 + rng.nextInt(H - 160);
            rect(c, p, lx, ly, 3, 2, new int[]{0xffd94e2a, 0xfff08b2d, 0xfff7c845}[rng.nextInt(3)]);
        }
        scatterFlowers(c, p, W, H, rng, new int[]{0xffff9f43, 0xffffc145, 0xfff5d76e, 0xffffe8b6}, 80);
    }

    // ---------------- Map 5: Frost Valley (Buzlu Kış) ----------------
    private static void drawFrostValley(Canvas c, Paint p, int W, int H, int barnVariant, boolean picket) {
        Random rng = new Random(6610L);
        rect(c, p, 0, 0, W, 42, 0xffa8d4ed);
        rect(c, p, 0, 42, W, 38, 0xffd6effa);
        cloud(c, p, 24, 12, 0xffffffff); cloud(c, p, 242, 10, 0xfff2faff);
        // Snow-capped alpine mountains
        drawPeak(c, p, -10, 125, 112, 34, 0xff6e92b5, 0xffffffff);
        drawPeak(c, p, 95, 255, 114, 24, 0xff5f84a8, 0xffffffff);
        drawPeak(c, p, 225, 375, 112, 38, 0xff6e92b5, 0xffffffff);

        // Snow-blanketed ground
        int ground = 0xffe6f4fa;
        rect(c, p, 0, 106, W, H - 106, ground);
        oval(c, p, -20, 118, 200, 190, 0xfff4fbff);
        oval(c, p, 160, 124, 380, 210, 0xffd7ebf5);

        // Frozen icy pond with specular shine
        oval(c, p, 212, 162, 342, 224, 0xff89c2db);
        oval(c, p, 220, 166, 334, 218, 0xffa7d8ee);
        rect(c, p, 242, 178, 36, 3, 0xffe8fbff);
        rect(c, p, 260, 188, 24, 2, 0xffe8fbff);

        drawBarn(c, p, 20, 82, barnVariant == 0 ? 2 : barnVariant, false);
        // Snow cap on barn roof
        rect(c, p, 16, 105, 84, 3, 0xffffffff);
        if (picket) drawPicketFence(c, p, 0, W, 142); else drawFence(c, p, 0, W, 142);

        drawPine(c, p, 326, 122, 1.05f, 0xff2b5c63, 0xff3d7a82, 0xfff5fbff);
        drawPine(c, p, -4, 134, 1.06f, 0xff2b5c63, 0xff3d7a82, 0xfff5fbff);
        drawPine(c, p, 162, 86, 0.72f, 0xff2b5c63, 0xff3d7a82, 0xfff5fbff);

        // Cute snowman near lower left
        drawSnowman(c, p, 34, H - 122);

        // Snow sparkles & soft blue shadows
        for (int i = 0; i < 180; i++) {
            int sx = rng.nextInt(W - 4), sy = 112 + rng.nextInt(H - 120);
            rect(c, p, sx, sy, 2, 2, rng.nextInt(3) == 0 ? 0xffffffff : 0xffc2deed);
        }
    }

    // ---------------- Map 6: Lavender Hills (Lavanta Yaylası) ----------------
    private static void drawLavenderHills(Canvas c, Paint p, int W, int H, int barnVariant, boolean picket) {
        Random rng = new Random(7703L);
        rect(c, p, 0, 0, W, 36, 0xff8b7ec8);
        rect(c, p, 0, 36, W, 34, 0xffd9b4dc);
        rect(c, p, 0, 62, W, 18, 0xffffe0b8);
        cloud(c, p, 30, 12, 0xfffdf0ff); cloud(c, p, 240, 18, 0xfff7e4fa);

        oval(c, p, -20, 44, 190, 120, 0xff7e69b5);
        oval(c, p, 130, 42, 390, 124, 0xff6e59a3);
        int ground = 0xff789c62;
        rect(c, p, 0, 96, W, H - 96, ground);

        // Windmill silhouette on the right hill
        drawWindmill(c, p, 276, 42);
        drawBarn(c, p, 20, 82, barnVariant, false);
        if (picket) drawPicketFence(c, p, 0, W, 142); else drawFence(c, p, 0, W, 142);

        // Lavender striped rows across lower meadow
        for (int row = 0; row < 14; row++) {
            int ry = 166 + row * 12;
            int col = row % 2 == 0 ? 0xff8e6fd1 : 0xffa68be0;
            for (int x = 8; x < W - 12; x += 10) {
                if (x > 110 && x < 250 && ry > H * 0.40f && ry < H * 0.64f) continue;
                rect(c, p, x, ry, 6, 4, col);
                rect(c, p, x + 2, ry - 2, 2, 2, 0xffd4c2fa);
            }
        }
        scatterGrass(c, p, W, H, rng, ground, 0xff5f804c, 0xff92b877, 160);
        scatterFlowers(c, p, W, H, rng, new int[]{0xffffffff, 0xffe2d1ff, 0xffc6a6ff, 0xffffe599}, 90);
    }

    // ---------------- Map 7: Enchanted Glade (Büyülü Orman) ----------------
    private static void drawEnchantedGlade(Canvas c, Paint p, int W, int H, int barnVariant, boolean picket) {
        Random rng = new Random(8808L);
        rect(c, p, 0, 0, W, 42, 0xff092126);
        rect(c, p, 0, 42, W, 42, 0xff0f383d);
        rect(c, p, 0, 84, W, 28, 0xff164d52);
        // Glowing sky spores
        for (int i = 0; i < 40; i++) rect(c, p, rng.nextInt(W), 8 + rng.nextInt(78), 2, 2, i % 2 == 0 ? 0xff7ef7d4 : 0xffffa6f5);

        // Ancient mossy stone arch behind meadow
        oval(c, p, 210, 44, 336, 152, 0xff284042);
        oval(c, p, 228, 62, 318, 152, 0xff134347);
        rect(c, p, 210, 108, 18, 44, 0xff325052);
        rect(c, p, 318, 108, 18, 44, 0xff325052);

        int ground = 0xff1d5247;
        rect(c, p, 0, 104, W, H - 104, ground);
        drawBarn(c, p, 20, 82, barnVariant == 0 ? 1 : barnVariant, true);
        if (picket) drawPicketFence(c, p, 0, W, 142); else drawFence(c, p, 0, W, 142);

        // Giant glowing cyan/magenta mushrooms
        drawGiantMushroom(c, p, 308, 158, 0xff5ce1e6);
        drawGiantMushroom(c, p, 16, 168, 0xffe066ff);
        drawGiantMushroom(c, p, 274, 212, 0xffe066ff);
        drawCrystal(c, p, 26, H - 110, 0xff7ef7d4);
        drawCrystal(c, p, W - 44, H - 120, 0xfff08cff);

        scatterGrass(c, p, W, H, rng, ground, 0xff133b33, 0xff2b7364, 260);
        scatterFlowers(c, p, W, H, rng, new int[]{0xff7ef7d4, 0xffffa6f5, 0xffb3fff0, 0xfffff099}, 115);
    }

    // ---------------- Shared Biome Helpers ----------------
    private static void scatterGrass(Canvas c, Paint p, int W, int H, Random rng, int ground, int dark, int light, int count) {
        for (int i = 0; i < count; i++) {
            int x = rng.nextInt(W - 4), y = 96 + rng.nextInt(H - 102);
            int col = rng.nextInt(3) == 0 ? dark : (rng.nextInt(2) == 0 ? light : ground);
            rect(c, p, x, y, 2, 1, col);
            rect(c, p, x + 3, y - 2, 1, 3, col);
        }
    }

    private static void scatterFlowers(Canvas c, Paint p, int W, int H, Random rng, int[] petals, int count) {
        for (int i = 0; i < count; i++) {
            int x = 6 + rng.nextInt(W - 12), y = 166 + rng.nextInt(H - 172);
            if (x > 112 && x < 248 && y > H * 0.42f && y < H * 0.66f && rng.nextInt(3) > 0) continue;
            int pc = petals[rng.nextInt(petals.length)];
            rect(c, p, x, y + 3, 1, 4, 0xff2f7d2e);
            rect(c, p, x - 2, y, 5, 3, pc);
            rect(c, p, x - 1, y - 1, 3, 5, pc);
            rect(c, p, x, y + 1, 1, 1, 0xffe59b25);
        }
    }

    private static void drawPeak(Canvas c, Paint p, int x0, int x1, int baseY, int topY, int shade, int light) {
        int mid = (x0 + x1) / 2;
        int h = baseY - topY;
        for (int y = 0; y < h; y += 3) {
            float f = y / (float) Math.max(1, h);
            int half = Math.round(((x1 - x0) * 0.5f) * f);
            rect(c, p, mid - half, topY + y, half, 3, shade);
            rect(c, p, mid, topY + y, half, 3, light);
        }
    }

    private static void drawPine(Canvas c, Paint p, int x, int y, float s, int cDark, int cLight, int snow) {
        rect(c, p, x + Math.round(14 * s), y + Math.round(42 * s), Math.max(4, Math.round(8 * s)), Math.round(24 * s), 0xff4f3425);
        for (int i = 0; i < 4; i++) {
            int w = Math.round((22 + i * 10) * s);
            int ty = y + Math.round(i * 11 * s);
            rect(c, p, x + Math.round(18 * s) - w / 2, ty, w, Math.round(12 * s), i % 2 == 0 ? cDark : cLight);
            if (snow != 0) rect(c, p, x + Math.round(18 * s) - w / 2, ty, w, 3, snow);
        }
    }

    private static void drawPalm(Canvas c, Paint p, int x, int y, float s) {
        for (int i = 0; i < 10; i++) {
            rect(c, p, x + Math.round(i * 1.4f * s), y - Math.round(i * 6 * s), Math.round(7 * s), Math.round(7 * s), i % 2 == 0 ? 0xff7d5333 : 0xff946640);
        }
        int tx = x + Math.round(14 * s), ty = y - Math.round(58 * s);
        int[] fronds = {-32, -16, 4, 22};
        for (int dx : fronds) {
            oval(c, p, tx + dx * s - 10, ty - 6, tx + dx * s + 16, ty + 8, dx < 0 ? 0xff2e8043 : 0xff419e52);
        }
        oval(c, p, tx - 4, ty + 2, tx + 2, ty + 8, 0xff593722);
        oval(c, p, tx + 2, ty + 3, tx + 8, ty + 9, 0xff593722);
    }

    private static void drawSnowman(Canvas c, Paint p, int x, int y) {
        oval(c, p, x - 12, y, x + 12, y + 22, 0xffffffff);
        oval(c, p, x - 9, y - 14, x + 9, y + 3, 0xfff5fbff);
        rect(c, p, x - 9, y - 3, 18, 4, 0xffd63c32); // scarf
        rect(c, p, x + 3, y, 4, 9, 0xffd63c32);
        rect(c, p, x - 4, y - 9, 2, 2, 0xff22252a); rect(c, p, x + 2, y - 9, 2, 2, 0xff22252a);
        rect(c, p, x, y - 6, 5, 2, 0xfff58a2d); // carrot nose
    }

    private static void drawPumpkin(Canvas c, Paint p, int x, int y) {
        rect(c, p, x + 5, y - 4, 3, 5, 0xff3b702c);
        oval(c, p, x - 2, y, x + 16, y + 14, 0xffd9661f);
        oval(c, p, x + 1, y + 1, x + 13, y + 13, 0xfff2842a);
        rect(c, p, x + 6, y + 1, 2, 12, 0xffc45318);
    }

    private static void drawStoneLantern(Canvas c, Paint p, int x, int y) {
        rect(c, p, x - 6, y + 16, 12, 4, 0xff787f85);
        rect(c, p, x - 3, y + 4, 6, 12, 0xff939ba1);
        rect(c, p, x - 6, y - 4, 12, 8, 0xffffe599);
        rect(c, p, x - 9, y - 8, 18, 4, 0xff5a6169);
    }

    private static void drawWindmill(Canvas c, Paint p, int x, int y) {
        rect(c, p, x, y + 14, 24, 56, 0xff5a506e);
        rect(c, p, x + 3, y + 14, 18, 56, 0xff72668a);
        oval(c, p, x - 2, y + 6, x + 26, y + 24, 0xff3d344d);
        // Sails
        rect(c, p, x + 10, y - 16, 4, 56, 0xffe8dff0);
        rect(c, p, x - 16, y + 10, 56, 4, 0xffe8dff0);
    }

    private static void drawGiantMushroom(Canvas c, Paint p, int x, int y, int glow) {
        rect(c, p, x - 5, y, 10, 22, 0xff8ea6a4);
        oval(c, p, x - 20, y - 14, x + 20, y + 6, glow);
        oval(c, p, x - 12, y - 10, x - 4, y - 4, 0xffffffff);
        oval(c, p, x + 4, y - 8, x + 10, y - 2, 0xffffffff);
    }

    private static void drawCrystal(Canvas c, Paint p, int x, int y, int color) {
        rect(c, p, x, y, 8, 22, color);
        rect(c, p, x + 2, y - 6, 4, 6, 0xffffffff);
        rect(c, p, x + 9, y + 6, 6, 16, color);
    }

    private static void cloud(Canvas c, Paint p, int x, int y, int col) {
        rect(c, p, x, y + 5, 34, 7, col);
        rect(c, p, x + 6, y + 1, 12, 8, col);
        rect(c, p, x + 17, y + 3, 11, 7, col);
    }

    private static void drawBarn(Canvas c, Paint p, int x, int y, int variant, boolean litWindows) {
        int bodyCol = variant == 1 ? 0xff328c86 : (variant == 2 ? 0xff3a6fb4 : 0xffc44335);
        int plankCol = variant == 1 ? 0xff256d68 : (variant == 2 ? 0xff2c548e : 0xffa5372c);
        int doorCol = variant == 1 ? 0xff2a7772 : (variant == 2 ? 0xff305f9e : 0xff9c3028);
        rect(c, p, x + 74, y + 10, 22, 72, 0xff8e9a99);
        rect(c, p, x + 76, y + 12, 16, 68, 0xffb9c4bf);
        oval(c, p, x + 74, y + 2, x + 96, y + 20, 0xff6f7c7d);
        rect(c, p, x - 2, y + 26, 80, 58, 0xff5d2925);
        rect(c, p, x, y + 28, 76, 54, bodyCol);
        for (int px = x + 4; px < x + 76; px += 6) rect(c, p, px, y + 28, 1, 54, plankCol);
        int[] widths = {90, 86, 80, 72, 62, 48};
        for (int i = 0; i < widths.length; i++) {
            rect(c, p, x + 38 - widths[i] / 2, y + 24 - i * 5, widths[i], 5, 0xff4b3836);
            rect(c, p, x + 38 - widths[i] / 2, y + 24 - i * 5, widths[i], 1, 0xff69514b);
        }
        rect(c, p, x - 4, y + 25, 84, 3, 0xfff1e6cf);
        rect(c, p, x, y + 28, 3, 54, 0xfff4ead4); rect(c, p, x + 73, y + 28, 3, 54, 0xfff4ead4);
        rect(c, p, x + 28, y + 9, 20, 16, 0xfff4ead4);
        rect(c, p, x + 30, y + 11, 16, 12, litWindows ? 0xffffdc78 : 0xff772b25);
        rect(c, p, x + 21, y + 43, 34, 39, 0xfff4ead4);
        rect(c, p, x + 23, y + 45, 14, 35, doorCol);
        rect(c, p, x + 39, y + 45, 14, 35, doorCol);
        for (int i = 0; i < 14; i++) {
            rect(c, p, x + 23 + i, y + 46 + i * 2, 2, 2, 0xfff4ead4);
            rect(c, p, x + 36 - i, y + 46 + i * 2, 2, 2, 0xfff4ead4);
            rect(c, p, x + 39 + i, y + 46 + i * 2, 2, 2, 0xfff4ead4);
            rect(c, p, x + 52 - i, y + 46 + i * 2, 2, 2, 0xfff4ead4);
        }
        rect(c, p, x - 3, y + 80, 82, 4, 0xff777b6a);
    }

    private static void drawPicketFence(Canvas c, Paint p, int x0, int x1, int y) {
        rect(c, p, x0, y + 4, x1 - x0, 3, 0xffc8bfa8); rect(c, p, x0, y + 13, x1 - x0, 3, 0xffc8bfa8);
        for (int x = x0 + 2; x < x1; x += 14) {
            rect(c, p, x - 1, y - 3, 10, 23, 0xff8b8271);
            rect(c, p, x, y - 2, 8, 21, 0xfff7f1df); rect(c, p, x + 2, y - 5, 4, 3, 0xfff7f1df);
            rect(c, p, x + 1, y, 2, 17, 0xffffffff);
        }
    }

    static void drawFlowerBed(Canvas c, Paint p, int x, int y) {
        rect(c, p, x, y, 58, 16, 0xff6b4228); rect(c, p, x + 2, y + 2, 54, 10, 0xff4b3020);
        rect(c, p, x, y + 12, 58, 4, 0xff98643c); rect(c, p, x + 2, y + 13, 54, 1, 0xffc58d55);
        int[] cs = {0xffff6b8b, 0xffffd23f, 0xffffffff, 0xff9c7bff};
        for (int i = 0; i < 5; i++) {
            int cx = x + 6 + i * 10;
            rect(c, p, cx, y - 3, 1, 5, 0xff3d8b38); rect(c, p, cx - 2, y - 5, 5, 4, cs[i % 4]);
        }
    }

    static void drawLamp(Canvas c, Paint p, int x, int y) {
        rect(c, p, x - 2, y + 6, 5, 25, 0xff3d332b); rect(c, p, x - 4, y + 30, 9, 3, 0xff2c251f);
        oval(c, p, x - 12, y - 11, x + 13, y + 13, 0x44ffd66b);
        rect(c, p, x - 4, y - 3, 9, 12, 0xff3a3028); rect(c, p, x - 3, y - 1, 7, 8, 0xffffe07b);
        rect(c, p, x - 5, y - 5, 11, 3, 0xff3a3028); rect(c, p, x - 2, y - 1, 3, 6, 0xfffff6c4);
    }

    static void drawSakura(Canvas c, Paint p, int x, int y) {
        rect(c, p, x - 3, y, 7, 36, 0xff6e4635); rect(c, p, x - 1, y + 3, 3, 30, 0xff8f5d45);
        int[][] offsets = {{-24, -18}, {-4, -24}, {12, -14}, {-18, 0}, {8, 2}};
        for (int i = 0; i < offsets.length; i++) {
            int bx = x + offsets[i][0], by = y + offsets[i][1];
            oval(c, p, bx - 2, by - 2, bx + 30, by + 24, 0xffb85b7b);
            oval(c, p, bx, by, bx + 27, by + 21, i % 2 == 0 ? 0xffffc4d5 : 0xffef98b4);
        }
        rect(c, p, x - 15, y - 10, 4, 3, 0xffffeef4); rect(c, p, x + 10, y - 8, 4, 3, 0xffffeef4);
    }

    private static void drawFence(Canvas c, Paint p, int x0, int x1, int y) {
        rect(c, p, x0, y + 3, x1 - x0, 4, 0xff8d6238);
        rect(c, p, x0, y + 3, x1 - x0, 2, 0xffd2a566);
        rect(c, p, x0, y + 13, x1 - x0, 4, 0xff8d6238);
        rect(c, p, x0, y + 13, x1 - x0, 2, 0xffd2a566);
        for (int x = x0 + 8; x < x1; x += 34) {
            rect(c, p, x - 1, y - 4, 9, 25, 0xff7b532f);
            rect(c, p, x + 1, y - 3, 6, 23, 0xffc99a5b);
            rect(c, p, x + 2, y - 3, 3, 20, 0xffdfb876);
        }
    }

    private static void drawTree(Canvas c, Paint p, int x, int y, float s, Random rng, int c0, int c1, int c2, int c3) {
        int trunkW = Math.max(6, (int) (12 * s));
        int trunkH = (int) (42 * s);
        rect(c, p, x + 14 - trunkW / 2, y + 22, trunkW, trunkH, 0xff5f3d25);
        rect(c, p, x + 15 - trunkW / 2, y + 22, Math.max(2, trunkW / 3), trunkH, 0xff875837);
        int[] cols = {c0, c1, c2, c3};
        int[][] blobs = {{-16, 4, 34, 28}, {4, -2, 38, 32}, {-6, -16, 36, 34}, {-22, -8, 28, 28}, {18, 12, 28, 24}};
        for (int i = 0; i < blobs.length; i++) {
            int bx = (int) (x + blobs[i][0] * s), by = (int) (y + blobs[i][1] * s);
            int bw = (int) (blobs[i][2] * s), bh = (int) (blobs[i][3] * s);
            oval(c, p, bx - 2, by - 2, bx + bw + 2, by + bh + 2, cols[0]);
            oval(c, p, bx, by, bx + bw, by + bh, cols[1 + (i % 2)]);
            for (int d = 0; d < 5; d++) {
                rect(c, p, bx + rng.nextInt(Math.max(2, bw - 4)), by + rng.nextInt(Math.max(2, bh - 4)), 3, 2, cols[3]);
            }
        }
    }

    private static void drawGarden(Canvas c, Paint p, int x, int y) {
        rect(c, p, x - 3, y - 3, 106, 92, 0xff6f472b);
        rect(c, p, x, y, 100, 86, 0xff5b3824);
        for (int r = 0; r < 5; r++) {
            int ry = y + 6 + r * 16;
            rect(c, p, x + 4, ry, 92, 8, 0xff774b30);
            rect(c, p, x + 4, ry, 92, 2, 0xff8d5c3c);
            for (int col = 0; col < 6; col++) {
                int cx = x + 10 + col * 15;
                if (r % 2 == 0) {
                    oval(c, p, cx - 5, ry - 5, cx + 6, ry + 5, 0xff2f7d35);
                    oval(c, p, cx - 4, ry - 4, cx + 5, ry + 4, 0xff62b54c);
                    rect(c, p, cx - 1, ry - 3, 2, 4, 0xff9ad86a);
                } else {
                    rect(c, p, cx - 1, ry - 5, 3, 6, 0xff4f9e3e);
                    rect(c, p, cx - 2, ry - 6, 1, 4, 0xff74c257);
                    rect(c, p, cx + 1, ry - 6, 1, 4, 0xff74c257);
                    rect(c, p, cx - 2, ry, 4, 4, 0xffef8d2c);
                }
            }
        }
    }

    private static void drawHayBale(Canvas c, Paint p, int x, int y) {
        rect(c, p, x - 1, y - 1, 28, 19, 0xff8b6426);
        rect(c, p, x, y, 26, 17, 0xffe4b94b);
        rect(c, p, x + 2, y + 2, 22, 3, 0xffebcb6b);
        rect(c, p, x + 7, y, 2, 17, 0xff9c742e); rect(c, p, x + 18, y, 2, 17, 0xff9c742e);
    }

    private static void drawSignpost(Canvas c, Paint p, int x, int y) {
        rect(c, p, x + 14, y, 4, 28, 0xff6e492b);
        rect(c, p, x, y - 10, 32, 15, 0xff5b3c24);
        rect(c, p, x + 2, y - 8, 28, 11, 0xffc39253);
    }

    private static void mushroom(Canvas c, Paint p, int x, int y, int capColor) {
        rect(c, p, x + 2, y + 3, 3, 4, 0xfff1e3c3);
        rect(c, p, x, y, 7, 4, capColor); rect(c, p, x + 2, y + 1, 1, 1, 0xffffffff); rect(c, p, x + 5, y + 1, 1, 1, 0xffffffff);
    }

    /** Draws the super-cute plush 128x120 cow sprite with warm cocoa outlines and big glossy eyes. */
    static void drawCow(Canvas sc, Paint p, float time, boolean blink, boolean happy, float reaction) {
        drawCow(sc, p, time, blink, happy, reaction, 0);
    }

    static void drawCow(Canvas sc, Paint p, float time, boolean blink, boolean happy, float reaction, int skin) {
        int sIdx = Math.max(0, Math.min(6, skin));
        int coat = new int[]{0xfffffbf2, 0xfffff1d6, 0xffd9a782, 0xffffe594, 0xffffd8e8, 0xfffff9f0, 0xff30395c}[sIdx];
        int shade = new int[]{0xffe8e1d5, 0xffebd5b0, 0xffc28e69, 0xfff2c968, 0xfff2b8cf, 0xffede0d1, 0xff232a47}[sIdx];
        int patch = new int[]{0xff3d2e2e, 0xffb87b42, 0xff5b341f, 0xffd28e20, 0xffe66f98, 0xff363038, 0xff181d33}[sIdx];
        int outline = sIdx == 6 ? 0xff13172b : 0xff3a2a28;
        int eyeColor = sIdx == 6 ? 0xff121524 : 0xff2c1e1d;

        sc.drawColor(0x00000000, android.graphics.PorterDuff.Mode.CLEAR);
        int tailSwing = (int) Math.round(Math.sin(time * (3.2f + reaction * 15f)) * (2.2f + reaction * 4.2f));
        int earFlap = (int) Math.round(Math.sin(time * 40f) * reaction * 2.8f);

        // Fluffy tail with soft heart-ish tuft
        urect(sc, p, 54, 27 + tailSwing, 5, 2, outline);
        urect(sc, p, 58, 24 + tailSwing, 2, 5, outline);
        oval(sc, p, 112, 38 + tailSwing * 2, 126, 52 + tailSwing * 2, outline);
        oval(sc, p, 114, 40 + tailSwing * 2, 124, 50 + tailSwing * 2, patch);

        // Stubby rounded hooves & chubby little legs
        for (int[] leg : LEGS) {
            int lx = leg[0], ly = leg[1];
            oval(sc, p, lx * 2 - 1, ly * 2 - 2, (lx + 6) * 2 + 1, (ly + 13) * 2 + 1, outline);
            oval(sc, p, lx * 2 + 1, ly * 2, (lx + 5) * 2 + 1, (ly + 11) * 2, coat);
            urect(sc, p, lx + 1, ly + 10, 4, 2, 0xff5a403a);
        }

        // Ultra-round plush body + warm belly shade
        oval(sc, p, 6, 30, 122, 99, outline);
        oval(sc, p, 9, 33, 119, 96, shade);
        oval(sc, p, 10, 33, 118, 91, coat);
        oval(sc, p, 34, 72, 94, 93, sIdx == 6 ? 0xff3b466e : 0xffffffff);

        // Soft organic body spots
        oval(sc, p, 14, 46, 34, 68, patch);
        oval(sc, p, 90, 50, 112, 70, patch);
        if (sIdx == 5) { // Calico warm ginger patches
            oval(sc, p, 20, 66, 38, 82, 0xffd1854a);
            oval(sc, p, 86, 62, 104, 78, 0xffd1854a);
        }

        // Cozy crimson ribbon collar + gleaming brass bell
        oval(sc, p, 42, 66, 86, 77, outline);
        oval(sc, p, 44, 68, 84, 75, 0xffe0433e);
        oval(sc, p, 54, 71, 74, 90, 0xff8f5d1a);
        oval(sc, p, 56, 73, 72, 88, 0xfff5c84c);
        oval(sc, p, 59, 75, 65, 81, 0xfffff7bf);
        urect(sc, p, 31, 41, 2, 2, 0xff5c3d14);

        // Rounded floppy kawaii ears with rosy pink inner ear
        int lEy = 22 - earFlap * 2, rEy = 22 + earFlap * 2;
        oval(sc, p, 8, lEy, 35, lEy + 21, outline);
        oval(sc, p, 11, lEy + 3, 32, lEy + 18, coat);
        oval(sc, p, 15, lEy + 6, 28, lEy + 15, 0xfff7a8b8);

        oval(sc, p, 93, rEy, 120, rEy + 21, outline);
        oval(sc, p, 96, rEy + 3, 117, rEy + 18, coat);
        oval(sc, p, 100, rEy + 6, 113, rEy + 15, 0xfff7a8b8);

        // Cute tiny baby rounded horns
        oval(sc, p, 27, 8, 39, 25, outline);
        oval(sc, p, 29, 10, 37, 23, 0xfff2dfb1);
        oval(sc, p, 89, 8, 101, 25, outline);
        oval(sc, p, 91, 10, 99, 23, 0xfff2dfb1);

        // Oversized adorable chubby head + fluffy cheeks
        oval(sc, p, 24, 10, 104, 77, outline);
        oval(sc, p, 27, 13, 101, 74, coat);
        oval(sc, p, 24, 38, 48, 66, coat);
        oval(sc, p, 80, 38, 104, 66, coat);

        // Fluffy forehead hair curl
        oval(sc, p, 52, 7, 68, 22, outline);
        oval(sc, p, 62, 6, 78, 22, outline);
        oval(sc, p, 54, 9, 67, 21, coat);
        oval(sc, p, 63, 8, 76, 21, coat);

        // Cute symmetric head spot (kept subtle so eyes shine!)
        oval(sc, p, 70, 16, 94, 34, patch);
        if (sIdx == 5) oval(sc, p, 34, 17, 52, 31, 0xffd1854a);

        // Starry Night shimmering freckles
        if (sIdx == 6) {
            int[][] stars = {{18, 42}, {108, 44}, {36, 18}, {90, 56}, {50, 16}, {78, 62}};
            for (int[] st : stars) rect(sc, p, st[0], st[1], 3, 3, 0xffffea94);
        }

        // Big glossy symmetrical kawaii eyes with double sparkle catchlights
        if (happy || blink) {
            if (happy) {
                int smileCol = sIdx == 6 ? 0xfffff8e8 : eyeColor;
                oval(sc, p, 38, 37, 54, 46, smileCol);
                oval(sc, p, 40, 41, 52, 49, coat);
                oval(sc, p, 74, 37, 90, 46, smileCol);
                oval(sc, p, 76, 41, 88, 49, coat);
            } else {
                int lid = sIdx == 6 ? 0xfffff8e8 : eyeColor;
                rect(sc, p, 38, 41, 14, 3, lid);
                rect(sc, p, 76, 41, 14, 3, lid);
            }
        } else {
            // Left eye
            oval(sc, p, 37, 33, 55, 51, eyeColor);
            if (sIdx == 6) oval(sc, p, 35, 31, 57, 53, 0xfffef8e8);
            if (sIdx == 6) oval(sc, p, 37, 33, 55, 51, eyeColor);
            oval(sc, p, 40, 35, 47, 42, 0xffffffff);
            oval(sc, p, 47, 43, 51, 47, 0xffffffff);
            rect(sc, p, 35, 33, 3, 2, eyeColor); // tiny lash

            // Right eye
            oval(sc, p, 73, 33, 91, 51, eyeColor);
            if (sIdx == 6) oval(sc, p, 71, 31, 93, 53, 0xfffef8e8);
            if (sIdx == 6) oval(sc, p, 73, 33, 91, 51, eyeColor);
            oval(sc, p, 76, 35, 83, 42, 0xffffffff);
            oval(sc, p, 83, 43, 87, 47, 0xffffffff);
            rect(sc, p, 90, 33, 3, 2, eyeColor); // tiny lash
        }

        // Soft glowing rosy blush cheeks
        oval(sc, p, 29, 49, 44, 57, happy ? 0xffff7a9c : 0xffffb0c4);
        oval(sc, p, 84, 49, 99, 57, happy ? 0xffff7a9c : 0xffffb0c4);
        rect(sc, p, 33, 51, 3, 2, 0xffffe3eb);
        rect(sc, p, 88, 51, 3, 2, 0xffffe3eb);

        // Plush rounded pink muzzle + cute nostrils + :3 / tongue smile
        oval(sc, p, 38, 50, 90, 75, outline);
        oval(sc, p, 41, 53, 87, 72, 0xfff7a8b6);
        oval(sc, p, 46, 54, 70, 60, 0xffffd1db);
        oval(sc, p, 49, 57, 54, 63, 0xff944656);
        oval(sc, p, 74, 57, 79, 63, 0xff944656);

        if (happy) {
            oval(sc, p, 56, 62, 72, 71, 0xff6b2c39);
            oval(sc, p, 59, 65, 69, 71, 0xffff829e);
        } else {
            rect(sc, p, 58, 65, 3, 2, 0xff944656);
            rect(sc, p, 61, 67, 6, 2, 0xff944656);
            rect(sc, p, 67, 65, 3, 2, 0xff944656);
        }
    }
}
