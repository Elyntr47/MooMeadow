package com.meadow.moomeadow;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import java.util.Random;

/** Original procedural pixel art, rasterized without anti-aliasing onto a low-res canvas. */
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
    private static final int[][] LEGS = {{12, 41}, {21, 43}, {38, 43}, {47, 41}};
    private static void oval(Canvas c, Paint p, float l, float t, float r, float b, int color) {
        p.setColor(color);
        TMP_RECT.left = l; TMP_RECT.top = t; TMP_RECT.right = r; TMP_RECT.bottom = b;
        c.drawOval(TMP_RECT, p);
    }

    static void drawBaseBackground(Canvas c, Paint p, int W, int H, int theme, int barnVariant, boolean picket) {
        Random rng = new Random(1847L);
        int ground = new int[]{0xff58a743, 0xff8ca248, 0xff65b956, 0xff7fb59c}[theme & 3];
        int grassDark = new int[]{0xff439237, 0xff73873a, 0xff4e9e43, 0xff649b86}[theme & 3];
        int grassLight = new int[]{0xff70bc52, 0xffa7b957, 0xff84cf68, 0xff9bcbb5}[theme & 3];
        rect(c, p, 0, 0, W, H, ground);
        // Soft morning sky peeking over layered green hills.
        rect(c, p, 0, 0, W, 48, 0xffc8ead8);
        cloud(c, p, 22, 12); cloud(c, p, 236, 9); cloud(c, p, 152, 22);
        oval(c, p, -30, 22, 180, 92, 0xff79be57);
        oval(c, p, 110, 20, 390, 96, 0xff6db34c);
        rect(c, p, 0, 55, W, H - 55, ground);

        // Distant orchard / treeline.
        int[] tx = {8, 48, 102, 136, 204, 236, 286, 332};
        for (int x : tx) drawTree(c, p, x, 42 + (x % 3) * 5, 0.72f, rng);

        // Red wooden barn with white trim, loft, and stone foundation.
        drawBarn(c, p, 20, 82, barnVariant);

        // Split-rail wooden pasture fence.
        if (picket) drawPicketFence(c, p, 0, W, 142); else drawFence(c, p, 0, W, 142);

        // Midground framing trees.
        drawTree(c, p, -14, 152, 1.12f, rng);
        drawTree(c, p, 332, 146, 1.1f, rng);
        drawTree(c, p, 302, 116, 0.78f, rng);

        // Winding worn grass / dirt path from barn door.
        for (int i = 0; i < 18; i++) {
            int py = 154 + i * 5;
            int px = 58 + (int)(i * 2.1f) + (int)(Math.sin(i * 0.7f) * 4);
            rect(c, p, px - (i / 5), py, 15 + i / 2, 4, i % 2 == 0 ? 0xffc6b46b : 0xffbda75f);
        }

        // Scattered meadow grass texture (deterministic, cached to bitmap).
        for (int i = 0; i < 310; i++) {
            int x = rng.nextInt(W - 4), y = 92 + rng.nextInt(H - 96);
            int col = rng.nextInt(3) == 0 ? grassDark : (rng.nextInt(2) == 0 ? grassLight : ground);
            rect(c, p, x, y, 2, 1, col);
            rect(c, p, x + 3, y - 2, 1, 3, col);
            if (rng.nextInt(4) == 0) rect(c, p, x - 2, y - 1, 1, 2, col);
        }

        // Kitchen garden plot in lower-right with cabbages and carrots.
        drawGarden(c, p, W - 112, H - 146);
        drawHayBale(c, p, 14, H - 112);
        drawHayBale(c, p, 42, H - 96);
        drawSignpost(c, p, W - 56, 196);

        // Wildflowers: daisies, buttercups, pink clover, blue cornflowers.
        int[] petals = theme == 1 ? new int[]{0xffff9f43,0xffffc145,0xffd96b38,0xfff5d76e} : (theme == 3 ? new int[]{0xffffffff,0xffe8f7ff,0xffd6f0ff,0xffffe8f0} : new int[]{0xfffff6d8, 0xffffd84d, 0xffff8fa3, 0xff83b8ff});
        for (int i = 0; i < 135; i++) {
            int x = 6 + rng.nextInt(W - 12), y = 166 + rng.nextInt(H - 172);
            // Keep central tap halo cleaner while still lush around edges.
            if (x > 112 && x < 248 && y > H * 0.42f && y < H * 0.66f && rng.nextInt(3) > 0) continue;
            int pc = petals[rng.nextInt(petals.length)];
            rect(c, p, x, y + 3, 1, 4, 0xff2f7d2e);
            rect(c, p, x - 2, y, 5, 3, pc);
            rect(c, p, x - 1, y - 1, 3, 5, pc);
            rect(c, p, x, y + 1, 1, 1, 0xffe59b25);
        }
        // Tiny red mushrooms by trees.
        mushroom(c, p, 19, 236); mushroom(c, p, 29, 241); mushroom(c, p, W - 24, 232);

        // Seasonal fallen leaves / blossoms / snow sparkles
        int seasonDot = theme == 1 ? 0xffe58a35 : (theme == 2 ? 0xffffb5c8 : (theme == 3 ? 0xffeaffff : 0));
        if (seasonDot != 0) for (int i = 0; i < 55; i++) rect(c, p, 4 + rng.nextInt(W - 8), 150 + rng.nextInt(H - 210), 2, 2, seasonDot);
    }

    private static void cloud(Canvas c, Paint p, int x, int y) {
        rect(c, p, x, y + 5, 34, 7, 0xffeef8e9);
        rect(c, p, x + 6, y + 1, 12, 8, 0xfff7fbf2);
        rect(c, p, x + 17, y + 3, 11, 7, 0xfff7fbf2);
    }

    private static void drawBarn(Canvas c, Paint p, int x, int y, int variant) {
        int bodyCol = variant == 1 ? 0xff328c86 : (variant == 2 ? 0xff3a6fb4 : 0xffc44335);
        int plankCol = variant == 1 ? 0xff256d68 : (variant == 2 ? 0xff2c548e : 0xffa5372c);
        int doorCol = variant == 1 ? 0xff2a7772 : (variant == 2 ? 0xff305f9e : 0xff9c3028);
        // Silo behind right side
        rect(c, p, x + 74, y + 10, 22, 72, 0xff8e9a99);
        rect(c, p, x + 76, y + 12, 16, 68, 0xffb9c4bf);
        oval(c, p, x + 74, y + 2, x + 96, y + 20, 0xff6f7c7d);
        // Main body outline + red planks
        rect(c, p, x - 2, y + 26, 80, 58, 0xff5d2925);
        rect(c, p, x, y + 28, 76, 54, bodyCol);
        for (int px = x + 4; px < x + 76; px += 6) rect(c, p, px, y + 28, 1, 54, plankCol);
        rect(c, p, x + 3, y + 30, 4, 50, 0xffd75643);
        // Gambrel roof (stepped pixel polygon)
        int[] widths = {90, 86, 80, 72, 62, 48};
        for (int i = 0; i < widths.length; i++) {
            rect(c, p, x + 38 - widths[i] / 2, y + 24 - i * 5, widths[i], 5, 0xff4b3836);
            rect(c, p, x + 38 - widths[i] / 2, y + 24 - i * 5, widths[i], 1, 0xff69514b);
        }
        rect(c, p, x - 4, y + 25, 84, 3, 0xfff1e6cf);
        // White corner boards and hayloft
        rect(c, p, x, y + 28, 3, 54, 0xfff4ead4); rect(c, p, x + 73, y + 28, 3, 54, 0xfff4ead4);
        rect(c, p, x + 28, y + 9, 20, 16, 0xfff4ead4);
        rect(c, p, x + 30, y + 11, 16, 12, 0xff772b25);
        for (int i = 0; i < 12; i++) {
            rect(c, p, x + 31 + i, y + 11 + i, 1, 1, 0xfff4ead4);
            rect(c, p, x + 45 - i, y + 11 + i, 1, 1, 0xfff4ead4);
        }
        // Big double doors with X braces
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
        int[][] offsets = {{-24,-18}, {-4,-24}, {12,-14}, {-18,0}, {8,2}};
        for (int i = 0; i < offsets.length; i++) {
            int bx = x + offsets[i][0], by = y + offsets[i][1];
            oval(c, p, bx - 2, by - 2, bx + 30, by + 24, 0xffb85b7b);
            oval(c, p, bx, by, bx + 27, by + 21, i % 2 == 0 ? 0xffffc4d5 : 0xffef98b4);
        }
        rect(c, p, x - 15, y - 10, 4, 3, 0xffffeef4); rect(c, p, x + 10, y - 8, 4, 3, 0xffffeef4);
    }
    private static void drawBlossomTree(Canvas c, Paint p, int x, int y, Random rng) {
        rect(c, p, x, y, 6, 34, 0xff6e4635);
        int[] pinks = {0xffd97996, 0xffee9bb3, 0xffffbdd0};
        for (int i = 0; i < 5; i++) {
            int bx = x - 22 + (i % 3) * 14 + rng.nextInt(5), by = y - 18 + (i / 2) * 10;
            oval(c, p, bx - 2, by - 2, bx + 30, by + 24, 0xffb85b7b);
            oval(c, p, bx, by, bx + 27, by + 21, pinks[i % 3]);
        }
    }
    private static void drawFence(Canvas c, Paint p, int x0, int x1, int y) {
        rect(c, p, x0, y + 3, x1 - x0, 4, 0xff8d6238);
        rect(c, p, x0, y + 3, x1 - x0, 2, 0xd2a566);
        rect(c, p, x0, y + 13, x1 - x0, 4, 0xff8d6238);
        rect(c, p, x0, y + 13, x1 - x0, 2, 0xd2a566);
        for (int x = x0 + 8; x < x1; x += 34) {
            rect(c, p, x - 1, y - 4, 9, 25, 0xff7b532f);
            rect(c, p, x + 1, y - 3, 6, 23, 0xffc99a5b);
            rect(c, p, x + 2, y - 3, 3, 20, 0xffdfb876);
        }
    }

    private static void drawTree(Canvas c, Paint p, int x, int y, float s, Random rng) {
        int trunkW = Math.max(6, (int)(12 * s));
        int trunkH = (int)(42 * s);
        rect(c, p, x + 14 - trunkW / 2, y + 22, trunkW, trunkH, 0xff5f3d25);
        rect(c, p, x + 15 - trunkW / 2, y + 22, Math.max(2, trunkW / 3), trunkH, 0xff875837);
        int[] cols = {0xff2f742f, 0xff3f8f3a, 0xff54a645, 0xff6cbe52};
        int[][] blobs = {{-16, 4, 34, 28}, {4, -2, 38, 32}, {-6, -16, 36, 34}, {-22, -8, 28, 28}, {18, 12, 28, 24}};
        for (int i = 0; i < blobs.length; i++) {
            int bx = (int)(x + blobs[i][0] * s), by = (int)(y + blobs[i][1] * s);
            int bw = (int)(blobs[i][2] * s), bh = (int)(blobs[i][3] * s);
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
        rect(c, p, x, y, 26, 17, 0xe4b94b);
        rect(c, p, x + 2, y + 2, 22, 3, 0xffebcb6b);
        rect(c, p, x + 7, y, 2, 17, 0xff9c742e); rect(c, p, x + 18, y, 2, 17, 0xff9c742e);
    }

    private static void drawSignpost(Canvas c, Paint p, int x, int y) {
        rect(c, p, x + 14, y, 4, 28, 0xff6e492b);
        rect(c, p, x, y - 10, 32, 15, 0xff5b3c24);
        rect(c, p, x + 2, y - 8, 28, 11, 0xffc39253);
    }

    private static void mushroom(Canvas c, Paint p, int x, int y) {
        rect(c, p, x + 2, y + 3, 3, 4, 0xfff1e3c3);
        rect(c, p, x, y, 7, 4, 0xffd94b3d); rect(c, p, x + 2, y + 1, 1, 1, 0xffffffff); rect(c, p, x + 5, y + 1, 1, 1, 0xffffffff);
    }

    /** Draws the 128x120 pixel sprite (all coordinates on a 2px art grid). */
    static void drawCow(Canvas sc, Paint p, float time, boolean blink, boolean happy, float reaction) {
        drawCow(sc, p, time, blink, happy, reaction, 0);
    }
    static void drawCow(Canvas sc, Paint p, float time, boolean blink, boolean happy, float reaction, int skin) {
        int sIdx = Math.max(0, Math.min(6, skin));
        int coat = new int[]{0xfff8f6ee, 0xffffefd2, 0xffd5a27e, 0xffffe38c, 0xffffd4e4, 0xfffff7ee, 0xff2e3656}[sIdx];
        int patch = new int[]{0xff202326, 0xffb87b42, 0xff5b341f, 0xffd28e20, 0xffe66f98, 0xff24252b, 0xff171b2e}[sIdx];
        sc.drawColor(0x00000000, android.graphics.PorterDuff.Mode.CLEAR);
        int tailSwing = (int)Math.round(Math.sin(time * (3.2f + reaction * 14f)) * (2f + reaction * 4f));
        int earFlap = (int)Math.round(Math.sin(time * 42f) * reaction * 2.4f);
        // Expressive tail with a big tap wag
        urect(sc, p, 55, 27 + tailSwing, 5, 2, 0xff202326);
        urect(sc, p, 59, 24 + tailSwing, 2, 5, 0xff202326);
        urect(sc, p, 57, 21 + tailSwing, 5, 5, 0xff202326);
        // Stubby chubby legs
        for (int i = 0; i < LEGS.length; i++) {
            int lx = LEGS[i][0], ly = LEGS[i][1];
            urect(sc, p, lx, ly, 6, 13, 0xff202326);
            urect(sc, p, lx + 1, ly, 4, 10, coat);
            urect(sc, p, lx + 1, ly + 10, 4, 2, 0xff2b2d30);
        }
        // Chubby round body silhouette + irregular black patches
        oval(sc, p, 8, 30, 120, 97, 0xff202326);
        oval(sc, p, 10, 32, 118, 95, coat);
        urect(sc, p, 8, 23, 9, 10, patch); urect(sc, p, 6, 26, 6, 5, patch);
        urect(sc, p, 46, 27, 10, 8, patch); urect(sc, p, 50, 24, 6, 5, patch);
        urect(sc, p, 10, 40, 6, 4, patch);
        // Red collar + tiny shiny brass bell
        urect(sc, p, 23, 34, 18, 3, 0xffd63c32);
        urect(sc, p, 28, 36, 8, 7, 0xff8f611b); urect(sc, p, 29, 37, 6, 5, 0xfff2c14e);
        urect(sc, p, 30, 37, 2, 1, 0xfffff0a6); urect(sc, p, 31, 41, 2, 2, 0xff5c3d14);
        // Ears flap and horns peek above the big round head
        int lEarY = 11 - earFlap, rEarY = 11 + earFlap;
        urect(sc, p, 6, lEarY, 11, 8, 0xff202326); urect(sc, p, 8, lEarY + 2, 7, 4, 0xfff3a4b0);
        urect(sc, p, 47, rEarY, 11, 8, 0xff202326); urect(sc, p, 49, rEarY + 2, 7, 4, 0xfff3a4b0);
        urect(sc, p, 14, 5, 4, 5, 0xff5e4d32); urect(sc, p, 15, 4, 2, 2, 0xfff0dda3); urect(sc, p, 15, 6, 2, 3, 0xfff0dda3);
        urect(sc, p, 46, 5, 4, 5, 0xff5e4d32); urect(sc, p, 47, 4, 2, 2, 0xfff0dda3); urect(sc, p, 47, 6, 2, 3, 0xfff0dda3);
        // Oversized adorable head + rounded cheeks
        oval(sc, p, 28, 12, 100, 76, 0xff202326);
        oval(sc, p, 30, 14, 98, 74, coat);
        oval(sc, p, 27, 38, 47, 60, coat); oval(sc, p, 81, 38, 101, 60, coat);
        // Hair tuft and cute patches
        urect(sc, p, 26, 5, 3, 5, patch); urect(sc, p, 29, 4, 3, 5, patch); urect(sc, p, 32, 6, 3, 3, patch);
        urect(sc, p, 16, 8, 7, 5, patch); urect(sc, p, 15, 11, 5, 4, patch);
        urect(sc, p, 35, 15, 10, 10, patch); urect(sc, p, 34, 18, 11, 8, patch); urect(sc, p, 40, 25, 5, 4, patch);
        if (sIdx == 5) { // Calico extra warm patches
            urect(sc, p, 12, 36, 6, 5, 0xffc47c42); urect(sc, p, 44, 11, 5, 5, 0xffc47c42); urect(sc, p, 19, 16, 3, 3, 0xffc47c42);
        }
        if (sIdx == 6) { // Starry dark-mode speckles + bright eye rim
            int[][] stars = {{10,35},{15,42},{48,35},{52,40},{21,14},{43,12},{26,30},{37,10},{14,28}};
            for (int[] st : stars) { urect(sc, p, st[0], st[1], 1, 1, 0xffffe88a); }
            urect(sc, p, 20, 17, 7, 8, 0xfffbf9f2);
        }
        // Rosy cheeks with highlight dot
        urect(sc, p, 18, 25, 6, 3, happy ? 0xffff7f99 : 0xffffb4c2); urect(sc, p, 19, 25, 2, 1, 0xffffdce3);
        urect(sc, p, 41, 27, 5, 3, happy ? 0xffff7f99 : 0xffffb4c2); urect(sc, p, 42, 27, 2, 1, 0xffffdce3);
        // Big expressive glossy eyes with double catchlights + tiny lashes
        if (happy || blink) {
            if (happy) {
                urect(sc, p, 22, 20, 1, 1, 0xff202326); urect(sc, p, 23, 19, 2, 1, 0xff202326); urect(sc, p, 25, 20, 1, 1, 0xff202326);
                urect(sc, p, 37, 20, 1, 1, 0xfff8f6ee); urect(sc, p, 38, 19, 3, 1, 0xfff8f6ee); urect(sc, p, 41, 20, 1, 1, 0xfff8f6ee);
            } else {
                urect(sc, p, 22, 21, 4, 1, 0xff202326); urect(sc, p, 37, 21, 6, 1, 0xfff8f6ee);
            }
        } else {
            urect(sc, p, 21, 18, 5, 6, 0xff202326); urect(sc, p, 22, 18, 2, 2, 0xffffffff); urect(sc, p, 24, 22, 1, 1, 0xffffffff);
            urect(sc, p, 20, 17, 1, 1, 0xff202326); urect(sc, p, 26, 17, 1, 1, 0xff202326);
            urect(sc, p, 36, 17, 8, 8, coat == 0xff2e3656 ? 0xfffbf9f2 : coat); urect(sc, p, 38, 19, 5, 6, 0xff202326); urect(sc, p, 39, 19, 2, 2, 0xffffffff); urect(sc, p, 41, 23, 1, 1, 0xffffffff);
        }
        // Soft pink muzzle + sweet cat-like mouth
        urect(sc, p, 21, 26, 22, 11, 0xff202326); urect(sc, p, 22, 27, 20, 9, 0xfff4a6b0);
        urect(sc, p, 24, 27, 7, 1, 0xffffcbd3);
        urect(sc, p, 25, 29, 2, 2, 0xff8d4553); urect(sc, p, 37, 29, 2, 2, 0xff8d4553);
        if (happy) {
            urect(sc, p, 30, 32, 4, 3, 0xff5d2832); urect(sc, p, 31, 34, 2, 1, 0xffff7f95);
        } else {
            urect(sc, p, 29, 32, 1, 1, 0xff8d4553); urect(sc, p, 30, 33, 4, 1, 0xff8d4553); urect(sc, p, 34, 32, 1, 1, 0xff8d4553);
        }
    }
}
