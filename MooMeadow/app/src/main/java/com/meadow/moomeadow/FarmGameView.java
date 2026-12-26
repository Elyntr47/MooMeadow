package com.meadow.moomeadow;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.widget.EditText;
import java.util.Random;

public class FarmGameView extends View implements UpdateManager.Listener {
    private static final int VW = 360, MAX_PARTICLES = 110, MAX_FLOATS = 24;
    private static final String CREDIT = "Yapan kişi: Enes Sayar";
    private static final int[] GREENS = {0xff2f7d32, 0xff6bc04d, 0xff95d96b};

    private final Paint p = new Paint();
    private final Paint spritePaint = new Paint();
    private final Paint screenPaint = new Paint();
    private final Paint ui = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect dstScreen = new Rect(), dstCow = new Rect(), tmpRect = new Rect();
    private final RectF rf = new RectF();
    private final Path clipPath = new Path();
    private final Typeface fReg = Typeface.create("sans-serif", Typeface.NORMAL);
    private final Typeface fBold = Typeface.create("sans-serif", Typeface.BOLD);
    private final Random rng = new Random();
    private final SharedPreferences prefs;
    private final SoundEngine sound;
    private final Vibrator vibrator;
    private final UpdateManager updater = new UpdateManager();

    private Bitmap screenBmp, bgBmp, blurBgBmp, cowBmp;
    private Canvas sc, cc;
    private int vh = 640, activeTab = 0, decorSigRendered = -999;
    private boolean tr = false;

    // Progression / customization state
    private long score, highScore, coins;
    private int level = 1, xp, powerLevel, theme = 0, barn = 0, skin = 0;
    private boolean thockOn = true, mooOn = true, hapticsOn = true, effectsOn = true, picket, beds, lamps, sakura;
    private float thockVolume = 0.85f, mooCooldownSec = 6f;

    // Combo & feel
    private int streak = 0, mult = 1, lastMult = 1;
    private float comboLeft = 0f, clock = 0f, squashAge = 10f, happyLeft = 0f, bannerLeft = 0f, splashTime = 0f;
    private float blinkLeft = 0f, nextBlink = 2.8f;
    private boolean blink = false, running = true, widgetDirty = false;
    private long lastTapMs = 0, lastFrameNanos = 0, lastMooMs = -20000, lastManualMooMs = -5000, lastWidgetPush = 0;
    private float nextMooInMs = 5500f;
    private int levelBannerLevel = 0;

    // Pool state
    private final float[] px = new float[MAX_PARTICLES], py = new float[MAX_PARTICLES], pvx = new float[MAX_PARTICLES], pvy = new float[MAX_PARTICLES], plife = new float[MAX_PARTICLES];
    private final int[] ptype = new int[MAX_PARTICLES];
    private int pc = 0;
    private final float[] fx = new float[MAX_FLOATS], fy = new float[MAX_FLOATS], flife = new float[MAX_FLOATS];
    private final String[] ftext = new String[MAX_FLOATS];
    private final int[] fscale = new int[MAX_FLOATS];
    private int fc = 0;

    // Settings scrolling / sliders
    private float settingsScroll = 0f, touchStartY = 0f, scrollStart = 0f, touchDownVirtualY = 0f;
    private float gardenScroll = 0f, groundYCurrent = -1f;
    private int draggingProp = -1;
    private float propOffsetX = 0f, propOffsetY = 0f;
    private int insetBottomPx = 0;
    private boolean touchMoved = false;
    private int draggingSlider = 0; // 1 thock volume, 2 moo cooldown
    private long confirmResetUntil = 0L;

    // OTA sheet state
    private boolean otaOpen = false;
    private String otaState = "idle", otaMessage = "";
    private UpdateManager.ReleaseInfo otaInfo;
    private int otaProgress = 0;
    private static final int[] SET_H = {50, 50, 58, 50, 58, 50, 50, 52, 56, 50, 112};

    public FarmGameView(Context context) {
        super(context);
        prefs = context.getSharedPreferences(GameData.PREFS, Context.MODE_PRIVATE);
        SharedPreferences.Editor initEd = prefs.edit(); FarmDecor.defaults(prefs, initEd); initEd.apply();
        sound = new SoundEngine(context);
        vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        screenPaint.setAntiAlias(false); screenPaint.setFilterBitmap(false); screenPaint.setDither(false);
        spritePaint.setAntiAlias(false); spritePaint.setFilterBitmap(false); spritePaint.setDither(false);
        p.setAntiAlias(false); rim.setStyle(Paint.Style.STROKE);
        syncFromPrefs();
        nextMooInMs = cooldownMs();
        lastMooMs = System.currentTimeMillis();
    }

    private float cooldownMs() { return mooCooldownSec * 1000f; }
    private long tapPower() { return 1L + powerLevel + (level - 1) / 4L; }
    private float comboWindow() { return 1.12f + Math.min(0.4f, (level - 1) * 0.03f); }
    private String T(String en, String tur) { return tr ? tur : en; }

    void syncFromPrefs() {
        tr = GameData.langTr(prefs);
        score = prefs.getLong("score", 0L);
        highScore = Math.max(prefs.getLong("high_score", 0L), score);
        coins = prefs.getLong("coins", 0L);
        level = prefs.getInt("level", 1); xp = prefs.getInt("xp", 0);
        powerLevel = prefs.getInt("power_level", 0);
        thockOn = prefs.getBoolean("thock_on", true);
        thockVolume = prefs.getFloat("thock_volume", 0.85f);
        mooOn = prefs.getBoolean("moo_on", true);
        mooCooldownSec = prefs.getFloat("moo_cooldown", 6f);
        hapticsOn = prefs.getBoolean("haptics", true);
        effectsOn = prefs.getBoolean("effects", true);
        theme = prefs.getInt("theme", 0); barn = prefs.getInt("barn_variant", 0); skin = prefs.getInt("cow_skin", 0);
        if (!GameData.skinUnlocked(prefs, skin)) { skin = 0; prefs.edit().putInt("cow_skin", 0).apply(); }
        picket = prefs.getBoolean("decor_picket", false); beds = prefs.getBoolean("decor_beds", true);
        lamps = prefs.getBoolean("decor_lamps", false); sakura = prefs.getBoolean("decor_sakura", false);
        int sig = GameData.decorSignature(prefs);
        if (sig != decorSigRendered && bgBmp != null) rebuildDecorBitmaps();
        postInvalidate();
    }

    private void rebuildDecorBitmaps() {
        if (backgroundCanvasReady() == false) return;
        PixelArt.drawBaseBackground(new Canvas(bgBmp), p, VW, vh, theme, barn, picket);
        blurBgBmp = Bitmap.createBitmap(VW, vh, Bitmap.Config.RGB_565);
        Bitmap tiny = Bitmap.createBitmap(24, Math.max(24, vh / 14), Bitmap.Config.RGB_565);
        Paint bp = new Paint(Paint.FILTER_BITMAP_FLAG);
        new Canvas(tiny).drawBitmap(bgBmp, null, new Rect(0, 0, tiny.getWidth(), tiny.getHeight()), bp);
        new Canvas(blurBgBmp).drawBitmap(tiny, null, new Rect(0, 0, VW, vh), bp);
        tiny.recycle();
        decorSigRendered = GameData.decorSignature(prefs);
    }
    private boolean backgroundCanvasReady() { return bgBmp != null; }

    @Override public android.view.WindowInsets onApplyWindowInsets(WindowInsets insets) {
        insetBottomPx = readBottomInset(insets); postInvalidate();
        return super.onApplyWindowInsets(insets);
    }
    private static int readBottomInset(WindowInsets wi) {
        if (wi == null) return 0;
        return Build.VERSION.SDK_INT >= 30 ? wi.getInsets(WindowInsets.Type.navigationBars()).bottom : wi.getSystemWindowInsetBottom();
    }
    private float navBottomMargin() {
        float s = Math.max(1f, getWidth() / (float)VW);
        int raw = insetBottomPx;
        if (Build.VERSION.SDK_INT >= 23 && getRootWindowInsets() != null) raw = Math.max(raw, readBottomInset(getRootWindowInsets()));
        return Math.max(20f, raw / s + 8f); // gesture/nav-bar inset + breathing room, detached from edge
    }
    private float navPillY() { return vh - navBottomMargin() - 52f; }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        vh = Math.max(620, Math.min(800, Math.round(VW * (h / (float)Math.max(1, w)))));
        dstScreen.set(0, 0, getWidth(), getHeight());
        screenBmp = Bitmap.createBitmap(VW, vh, Bitmap.Config.RGB_565); sc = new Canvas(screenBmp);
        bgBmp = Bitmap.createBitmap(VW, vh, Bitmap.Config.RGB_565);
        cowBmp = Bitmap.createBitmap(128, 120, Bitmap.Config.ARGB_8888); cc = new Canvas(cowBmp);
        decorSigRendered = -999;
        rebuildDecorBitmaps();
    }

    // ---------------- Game loop ----------------
    private void update(float dt, long now) {
        clock += dt;
        float targetGY = activeTab == 1 ? 256f : vh * 0.56f;
        if (groundYCurrent < 0f) groundYCurrent = targetGY;
        groundYCurrent += (targetGY - groundYCurrent) * Math.min(1f, dt * 11f);
        if (splashTime < 3f) splashTime = Math.min(3f, splashTime + dt);
        squashAge += dt;
        if (happyLeft > 0f) happyLeft = Math.max(0f, happyLeft - dt);
        if (bannerLeft > 0f) bannerLeft = Math.max(0f, bannerLeft - dt);
        nextBlink -= dt;
        if (nextBlink <= 0f) { blink = true; blinkLeft = 0.14f; nextBlink = 2.5f + rng.nextFloat() * 2.9f; }
        if (blink) { blinkLeft -= dt; if (blinkLeft <= 0f) blink = false; }
        if (comboLeft > 0f) { comboLeft -= dt; if (comboLeft <= 0f) { comboLeft = 0; streak = 0; mult = 1; } }
        if (activeTab == 0) {
            for (int i = 0; i < pc; i++) {
                plife[i] -= dt;
                if (plife[i] <= 0f) { remParticle(i); i--; continue; }
                if (ptype[i] == 0) pvy[i] += 160f * dt; else pvx[i] += (float)Math.sin(clock * 5f + i) * 8f * dt;
                px[i] += pvx[i] * dt; py[i] += pvy[i] * dt;
            }
            for (int i = 0; i < fc; i++) { flife[i] -= dt; if (flife[i] <= 0f) { remFloat(i); i--; continue; } fy[i] -= 46f * dt; }
        }
        if (widgetDirty && now - lastWidgetPush > 1100L) pushWidgets(now);
        if (levelBannerLevel > 0 && bannerLeft <= 0f) levelBannerLevel = 0;
    }

    private void pushWidgets(long now) {
        widgetDirty = false; lastWidgetPush = now;
        prefs.edit().putLong("score", score).putLong("high_score", highScore).apply();
        BaseCowWidgetProvider.pushAll(getContext());
    }

    private void remParticle(int i) { int n = --pc; px[i]=px[n]; py[i]=py[n]; pvx[i]=pvx[n]; pvy[i]=pvy[n]; plife[i]=plife[n]; ptype[i]=ptype[n]; }
    private void remFloat(int i) { int n = --fc; fx[i]=fx[n]; fy[i]=fy[n]; flife[i]=flife[n]; ftext[i]=ftext[n]; fscale[i]=fscale[n]; }
    private void addParticle(float x, float y, int type) {
        if (pc >= MAX_PARTICLES) return;
        int i = pc++; px[i] = x; py[i] = y; ptype[i] = type;
        if (type == 0) { pvx[i] = -80 + rng.nextFloat()*160; pvy[i] = -125 - rng.nextFloat()*80; plife[i] = 0.5f + rng.nextFloat()*0.25f; }
        else { pvx[i] = -20 + rng.nextFloat()*40; pvy[i] = -45 - rng.nextFloat()*40; plife[i] = 0.85f + rng.nextFloat()*0.35f; }
    }
    private void addFloat(float x, float y, String text, int scale) {
        if (fc >= MAX_FLOATS) remFloat(0);
        int i = fc++; fx[i] = Math.max(34, Math.min(VW-34, x)); fy[i] = y; flife[i] = 0.95f; ftext[i] = text; fscale[i] = scale;
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        long ns = System.nanoTime();
        float dt = lastFrameNanos == 0 ? 0.016f : Math.min(0.05f, (ns - lastFrameNanos) / 1e9f);
        lastFrameNanos = ns;
        if (running) update(dt, System.currentTimeMillis());
        renderPixelScene();
        canvas.drawBitmap(screenBmp, null, dstScreen, screenPaint);
        if (activeTab == 0) drawFarmFloatingControls(canvas);
        if (splashTime < 3f) drawSplash(canvas);
        if (activeTab != 0) drawGlassTab(canvas, activeTab);
        drawBottomNav(canvas);
        drawToast(canvas);
        if (otaOpen) drawOtaSheet(canvas);
        if (running) postInvalidateOnAnimation(); // native display rate (60 / 120 Hz)
    }

    private static float clamp01(float x) { return x < 0f ? 0f : (x > 1f ? 1f : x); }
    private static float easeOutBack(float x) { float c1=1.70158f, c3=c1+1f, t=x-1f; return 1f+c3*t*t*t+c1*t*t; }

    private void renderPixelScene() {
        sc.drawBitmap(bgBmp, 0, 0, screenPaint);
        drawButterfly(62 + (float)Math.sin(clock * 0.9f) * 22f, vh * 0.38f + (float)Math.cos(clock * 1.5f) * 13f);
        drawButterfly(296 + (float)Math.cos(clock * 0.7f) * 24f, vh * 0.33f + (float)Math.sin(clock * 1.4f) * 16f);
        float groundY = groundYCurrent < 0f ? vh * 0.56f : groundYCurrent;
        FarmDecor.drawAll(sc, p, prefs, VW, vh);
        float reaction = happyLeft / 0.28f;
        PixelArt.drawCow(cc, p, clock, blink, happyLeft > 0f, reaction, skin);
        float k = squashAge < 0.65f ? (float)Math.exp(-squashAge * 10f) * (float)Math.cos(squashAge * 34f) : 0f;
        float breathe = (float)Math.sin(clock * 2.5f) * 0.008f;
        float ep = clamp01(splashTime / 1.05f);
        float es = splashTime < 1.2f ? 0.4f + 0.6f * Math.max(0f, easeOutBack(ep)) : 1f;
        float lift = splashTime < 1.05f ? -(1f - ep) * 65f : 0f;
        float cw = 198f * (1f + k * 0.19f - breathe) * es, ch = 186f * (1f - k * 0.16f + breathe) * es;
        float left = (VW - cw) * 0.5f, bottom = groundY + 13f + lift + (happyLeft > 0f ? -2f : 0f);
        p.setColor(0x440f3f1e); sc.drawOval(110, groundY - 10, 250, groundY + 7, p);
        spritePaint.setAlpha((int)(255 * clamp01(splashTime / 0.35f)));
        dstCow.set(Math.round(left), Math.round(bottom - ch), Math.round(left + cw), Math.round(bottom));
        sc.drawBitmap(cowBmp, null, dstCow, spritePaint);
        spritePaint.setAlpha(255);
        if (lamps) { p.setColor((int)(55 + 25 * Math.sin(clock * 3)) << 24 | 0x00ffd66b); sc.drawOval(156, 108, 218, 170, p); }
        for (int i = 0; i < pc; i++) {
            int x = Math.round(px[i]), y = Math.round(py[i]);
            if (ptype[i] == 0) { PixelArt.rect(sc, p, x, y, 3, 5, GREENS[i % 3]); PixelArt.rect(sc, p, x + 1, y - 2, 1, 3, 0xff8ad65f); }
            else drawHeart(x - 4, y - 4, i % 2 == 0 ? 0xffff6f91 : 0xffff9eb5);
        }
        for (int i = 0; i < fc; i++) {
            int a = (int)(255 * Math.min(1f, flife[i] * 2.6f));
            int col = 0xff000000 | (a << 24) | (fscale[i] >= 3 ? 0xffd54b : 0xffffff);
            PixelFont.draw(sc, p, ftext[i], fx[i], fy[i], fscale[i], col, 0xff203820, true);
        }
        if (activeTab == 0) drawFarmHud();
        if (bannerLeft > 0f && (levelBannerLevel > 0 || (effectsOn && mult > 1))) {
            int by = Math.round(groundY - 238f);
            PixelArt.rect(sc, p, 76, by - 4, 208, 25, 0xff3a2a1e);
            PixelArt.rect(sc, p, 78, by - 2, 204, 21, 0xffffd86b);
            String msg = levelBannerLevel > 0 ? (tr ? "SEVIYE " + levelBannerLevel + "!" : "LEVEL " + levelBannerLevel + "!") : "COMBO X" + mult + "!";
            PixelFont.draw(sc, p, msg, VW / 2f, by + 3, 2, 0xffb33c2b, 0, true);
        }
    }

    private void drawButterfly(float bx, float by) {
        int x = Math.round(bx), y = Math.round(by), w = ((int)(clock * 12) % 2 == 0) ? 4 : 2;
        PixelArt.rect(sc, p, x-w-1, y-2, w, 4, 0xffffd64d); PixelArt.rect(sc, p, x+2, y-2, w, 4, 0xffffd64d); PixelArt.rect(sc, p, x, y-1, 2, 4, 0xff4a3422);
    }
    private void drawHeart(int x, int y, int c) {
        PixelArt.rect(sc,p,x+1,y,2,1,c); PixelArt.rect(sc,p,x+5,y,2,1,c); PixelArt.rect(sc,p,x,y+1,8,3,c);
        PixelArt.rect(sc,p,x+1,y+4,6,1,c); PixelArt.rect(sc,p,x+2,y+5,4,1,c); PixelArt.rect(sc,p,x+3,y+6,2,1,c); PixelArt.rect(sc,p,x+1,y+1,2,1,0xffffd7e1);
    }
    private void pixelPanel(int x, int y, int w, int h, int fill) {
        PixelArt.rect(sc, p, x+2, y+3, w, h, 0x440a2b16); PixelArt.rect(sc, p, x, y, w, h, 0xff3e2c1e);
        PixelArt.rect(sc, p, x+2, y+2, w-4, h-4, fill);
    }

    private void drawFarmHud() {
        pixelPanel(6, 8, 114, 38, 0xf0fff3d6); PixelFont.draw(sc,p,tr?"SKOR":"SCORE",12,12,1,0xff7a532f,0,false); PixelFont.draw(sc,p,fmt(score),12,24,2,0xff2d2620,0,false);
        pixelPanel(124, 8, 114, 38, 0xf0fff3d6); PixelFont.draw(sc,p,tr?"REKOR":"BEST",130,12,1,0xff7a532f,0,false); PixelFont.draw(sc,p,fmt(highScore),130,24,2,0xffb87818,0,false);
        pixelPanel(244, 8, 48, 38, thockOn ? 0xe8e4f4d0 : 0xf0ffd3cc);
        PixelArt.rect(sc,p,254,22,5,10,0xff3b3228); PixelArt.rect(sc,p,259,18,4,18,0xff3b3228);
        if (!thockOn) { for(int i=0;i<10;i++) PixelArt.rect(sc,p,265+i,19+i,2,2,0xffd63c32); } else PixelArt.rect(sc,p,267,21,3,12,0xff3b3228);
        pixelPanel(296, 8, 58, 38, 0xf0e6f3dc); PixelFont.draw(sc,p,tr?"TR":"EN",325,23,2,0xff2f5d36,0,true);

        // Combo meter (up to x16)
        pixelPanel(6, 52, 176, 30, 0xf0fff3d6);
        PixelFont.draw(sc,p,(tr?"KOMBO X":"COMBO X")+mult,12,57,1,mult>1?0xffd4432f:0xff5a432d,0,false);
        PixelArt.rect(sc,p,103,58,72,7,0xffd7c69c);
        int bw = Math.round(72 * Math.min(1f, comboLeft / comboWindow()));
        PixelArt.rect(sc,p,103,58,bw,7,mult>=8?0xffe94f37:(mult>1?0xfff0b429:0xff77bd5b));
        // Small pips show progress to next x multiplier step
        int stepProg = mult >= 16 ? 3 : (streak % 3);
        for (int i=0;i<3;i++) PixelArt.rect(sc,p,103+i*12,68,8,2,i<stepProg?0xffd4432f:0xffc8b68c);

        // Level & XP bar
        pixelPanel(188, 52, 166, 30, 0xf0eaf6dc);
        PixelFont.draw(sc,p,"LV"+level,194,57,1,0xff2f6633,0,false);
        int need = GameData.xpNeeded(level);
        PixelArt.rect(sc,p,228,58,118,8,0xffcbd8bc);
        PixelArt.rect(sc,p,228,58,Math.round(118 * Math.min(1f, xp/(float)need)),8,0xff56b86b);
        PixelFont.draw(sc,p,tr?"GELISIM":"PROGRESS",253,70,1,0xff56804d,0,false);
    }
    private void drawMiniHudBackdrop() { /* full glass pages cover the meadow below */ }
    private static String fmt(long n) { return n > 9999999L ? (n/1000000L)+"M" : (n > 99999L ? (n/1000L)+"K" : String.valueOf(n)); }

    // ---------------- Native-resolution Liquid Glass & opening overlays ----------------
    private void glassCard(Canvas c, float x, float y, float w, float h, float radius) {
        rf.set(x + 1, y + 4, x + w + 1, y + h + 4); ui.setShader(null); ui.setColor(0x66080e14); c.drawRoundRect(rf, radius, radius, ui);
        rf.set(x, y, x + w, y + h);
        ui.setShader(new LinearGradient(x, y, x, y + h, new int[]{0xB84A5868, 0xB8232B34, 0xC21B2128}, new float[]{0f, 0.28f, 1f}, Shader.TileMode.CLAMP));
        c.drawRoundRect(rf, radius, radius, ui); ui.setShader(null);
        rim.setColor(0x88C9F4FF); rim.setStrokeWidth(1.3f); c.drawRoundRect(rf, radius, radius, rim);
        // Specular top edge
        ui.setColor(0x44FFFFFF); rf.set(x + radius * 0.6f, y + 2, x + w - radius * 0.6f, y + 4); c.drawRoundRect(rf, 2, 2, ui);
    }
    private void label(Canvas c, String s, float x, float y, float size, int color, boolean bold, Paint.Align align) {
        ui.setShader(null); ui.setTypeface(bold ? fBold : fReg); ui.setTextSize(size); ui.setColor(color); ui.setTextAlign(align);
        canvasText(c, s, x, y);
    }
    private void canvasText(Canvas c, String s, float x, float y) { c.drawText(s, x, y, ui); }
    private void pill(Canvas c, float x, float y, float w, float h, String s, int bg, int fg, float size) {
        rf.set(x, y, x + w, y + h); ui.setShader(null); ui.setColor(bg); c.drawRoundRect(rf, h / 2f, h / 2f, ui);
        Paint.FontMetrics fm = ui.getFontMetrics();
        label(c, s, x + w / 2f, y + h / 2f - (fm.ascent + fm.descent) / 2f, size, fg, true, Paint.Align.CENTER);
    }

    private void drawSplash(Canvas canvas) {
        float a = splashTime < 0.35f ? splashTime / 0.35f : (splashTime > 2.65f ? clamp01((2.95f - splashTime) / 0.3f) : 1f);
        float s = getWidth() / (float)VW, groundY = vh * 0.56f;
        canvas.save(); canvas.scale(s, s);
        // Parallax farm background sweep during splash fade
        float sweepX = VW * 0.5f * (1f - a);
        ui.setColor(0x33162f1d); ui.setAlpha((int)(150 * (1f - a * 0.4f))); canvas.drawRect(0, 0, VW, vh, ui); ui.setAlpha(255);
        // Light sweep animation
        float lightPos = VW * 0.5f + (float)Math.sin(splashTime * 1.8f) * VW * 0.15f;
        ui.setColor(0x6rGREATER);
        // Scale animation: springy ease-out
        float ts = 0.86f + 0.14f * Math.max(0f, easeOutBack(clamp01(splashTime / 0.85f)));
        canvas.save(); canvas.translate(VW / 2f, groundY - 236f); canvas.scale(ts, ts);
        // Layered rounded rect glow
        rf.set(-130, -32, 130, 32); ui.setColor((int)(232 * a) << 24 | 0x00fff4d8); canvas.drawRoundRect(rf, 18, 18, ui);
        // Inner accent
        rf.set(-124, -25, 124, 25); ui.setColor((int)(232 * a) << 24 | 0x00fff4d8); canvas.drawRoundRect(rf, 14, 14, ui);
        // Rim highlight
        rim.setColor(0x99ffffff); rim.setStrokeWidth(1.5f); canvas.drawRoundRect(rf, 14, 14, rim);
        // Specular top edge
        ui.setColor(0x55ffffff); rf.set(-124 + 8, 0, -124 + 24, 4); canvas.drawRoundRect(rf, 2, 2, ui);
        label(canvas, "MOO MEADOW", 0, 5, 20, 0xff3b2a1d, true, Paint.Align.CENTER);
        label(canvas, T("A COZY PIXEL PASTURE", "MUTLU PİKSEL ÇAYIRI"), 0, 17, 8.5f, 0xbb7b5b38, false, Paint.Align.CENTER);
        canvas.restore();
        // Springy cow drop-in animation
        float cowSpring = 1f;
        if (splashTime < 0.8f) {
            // Bounce ease-out: t -> t*t*3 - 2*t*t + 1.333*t + 0.067 (approx spring)
            float t = splashTime / 0.8f;
            cowSpring = t * t * 3f - t * t * 2f + 1.333f * t + 0.067f;
        } else if (splashTime < 1.6f) {
            // Hold then gentle settle
            cowSpring = 1f - (splashTime - 0.8f) / 0.8f * 0.15f;
        }
        float cy = groundY + 22f;
        float cw = 198f * cowSpring, ch = 186f * cowSpring;
        float left = (VW - cw) * 0.5f, bottom = groundY + 22f;
        p.setColor(0x440f3f1e); sc.drawOval(110, groundY - 10, 250, groundY + 7, p);
        spritePaint.setAlpha((int)(255 * clamp01(splashTime / 0.35f)));
        dstCow.set(Math.round(left), Math.round(bottom - ch), Math.round(left + cw), Math.round(bottom));
        sc.drawBitmap(cowBmp, null, dstCow, spritePaint);
        spritePaint.setAlpha(255);
        // Bell glint effect when cow settles
        if (splashTime > 0.5f && splashTime < 1.3f) {
            float glint = Math.max(0f, 1f - Math.abs(splashTime - 0.9f) / 0.4f);
            p.setColor(0x66ffffff); sc.drawRect( left + 50, bottom - ch + 10, left + 80, bottom - ch + 14, p);
        }
        // Rim under cow
        rf.set(42, cy, VW - 42, cy + 32); ui.setColor(0x99ffffff); rim.setStrokeWidth(1.2f); canvas.drawRoundRect(rf, 11, 11, rim);
        // Credit with fade-in/out
        float creditAlpha = a;
        if (splashTime > 2.0f) creditAlpha = clamp01((2.95f - splashTime) / 0.35f);
        label(canvas, CREDIT, VW / 2f, cy + 20, 11.5f, 0xff3f2d20, true, Paint.Align.CENTER);
        canvas.restore();
    }

    private float pillDragX = 0f; // dragged thumb position offset
private boolean draggingPill = false; // touch drag state

private void drawBottomNav(Canvas canvas) {
        float s = getWidth() / (float)VW;
        canvas.save(); canvas.scale(s, s);
        float py = navPillY();
        // Soft detached drop shadow
        rf.set(34, py + 5, 326, py + 57); ui.setShader(null); ui.setColor(0x66091210); canvas.drawRoundRect(rf, 28, 28, ui);
        // Real blurred farm backdrop clipped to capsule for Liquid Glass translucency
        Path cap = new Path(); rf.set(32, py, 328, py + 52); cap.addRoundRect(rf, 26, 26, Path.Direction.CW);
        canvas.save(); canvas.clipPath(cap); canvas.drawBitmap(blurBgBmp, 0, 0, screenPaint); canvas.restore();
        rf.set(32, py, 328, py + 52); ui.setColor(0xb81f2931); canvas.drawRoundRect(rf, 26, 26, ui);
        rim.setColor(0x77e6f8ff); rim.setStrokeWidth(1.4f); canvas.drawRoundRect(rf, 26, 26, rim);
        // Glass thumb indicator with drag offset
        float thumbX = 68f + (draggingPill ? pillDragX : 0f);
        rf.set(thumbX - 24, py - 21, thumbX + 24, py + 21); ui.setColor(0x334dffaa); canvas.drawRoundRect(rf, 21, 21, ui);
        rf.set(thumbX - 20, py - 18, thumbX + 20, py + 18); ui.setColor(0xff98f2ba); canvas.drawRoundRect(rf, 18, 18, ui);
        // Tab indicator springs back if not dragging
        if (!draggingPill) {
            // Simple spring logic: dragX gradually returns to nearest tab center
            float targetX = 68f + (activeTab * 76f);
            float dx = targetX - thumbX;
            pillDragX += dx * 0.2f; // spring decay
            // Clamp to valid range
            pillDragX = Math.max(-24f, Math.min(24f, pillDragX));
        }
        for (int i = 0; i < 4; i++) {
            float cx = 68 + i * 76f, cy = py + 26f; boolean sel = activeTab == i;
            if (sel) {
                rf.set(cx - 24, cy - 21, cx + 24, cy + 21); ui.setColor(0x334dffaa); canvas.drawRoundRect(rf, 21, 21, ui);
                rf.set(cx - 20, cy - 18, cx + 20, cy + 18); ui.setColor(0xff98f2ba); canvas.drawRoundRect(rf, 18, 18, ui);
            }
            drawNavIcon(canvas, i, cx, cy, sel);
        }
        // Drag handle accent line
        ui.setColor(0x66ffffff); rf.set(68 - 8f + pillDragX, py + 2.5f, 302 + pillDragX, py + 4.5f); canvas.drawRoundRect(rf, 2, 2, ui);
        canvas.restore();
    }

    private void drawNavIcon(Canvas c, int idx, float cx, float cy, boolean active) {
        int col = active ? 0xff153826 : 0xf0eef7f3;
        iconPaint.setStyle(Paint.Style.FILL); iconPaint.setColor(col); iconPaint.setStrokeWidth(2.2f); iconPaint.setStrokeCap(Paint.Cap.ROUND);
        if (idx == 0) { // Barn icon
            Path r = new Path(); r.moveTo(cx - 11, cy - 1); r.lineTo(cx, cy - 11); r.lineTo(cx + 11, cy - 1); r.close(); c.drawPath(r, iconPaint);
            c.drawRect(cx - 9, cy - 2, cx + 9, cy + 10, iconPaint);
            iconPaint.setColor(active ? 0xff98f2ba : 0xff27353d); c.drawRect(cx - 3, cy + 3, cx + 3, cy + 10, iconPaint);
        } else if (idx == 1) { // Flower icon
            iconPaint.setStyle(Paint.Style.STROKE); iconPaint.setColor(col);
            c.drawLine(cx, cy + 1, cx, cy + 12, iconPaint); c.drawLine(cx, cy + 8, cx - 4, cy + 6, iconPaint);
            iconPaint.setStyle(Paint.Style.FILL);
            for (int k=0;k<5;k++) { double ang = k*Math.PI*2/5 - Math.PI/2; c.drawCircle(cx + (float)Math.cos(ang)*5.5f, cy - 4 + (float)Math.sin(ang)*5.5f, 4f, iconPaint); }
            iconPaint.setColor(0xffffd36b); c.drawCircle(cx, cy - 4, 3.2f, iconPaint);
        } else if (idx == 2) { // Rising XP bars
            c.drawRoundRect(new RectF(cx - 10, cy + 3, cx - 5, cy + 11), 2, 2, iconPaint);
            c.drawRoundRect(new RectF(cx - 2.5f, cy - 2, cx + 2.5f, cy + 11), 2, 2, iconPaint);
            c.drawRoundRect(new RectF(cx + 5, cy - 10, cx + 10, cy + 11), 2, 2, iconPaint);
        } else { // Settings gear
            iconPaint.setStyle(Paint.Style.STROKE); iconPaint.setColor(col); iconPaint.setStrokeWidth(2.4f);
            c.drawCircle(cx, cy, 7f, iconPaint); iconPaint.setStrokeWidth(2.8f);
            for (int k=0;k<8;k++) { double a = k*Math.PI/4; c.drawLine(cx+(float)Math.cos(a)*7, cy+(float)Math.sin(a)*7, cx+(float)Math.cos(a)*10, cy+(float)Math.sin(a)*10, iconPaint); }
            c.drawCircle(cx, cy, 2.5f, iconPaint);
        }
    }

    private void drawFarmFloatingControls(Canvas canvas) {
        float s = getWidth() / (float)VW; canvas.save(); canvas.scale(s, s);
        float y = navPillY() - 54f, w = 100, h = 42, x = 252;
        long now = System.currentTimeMillis(); boolean ready = now - lastManualMooMs >= 1800L;
        rf.set(x, y, x + w, y + h); ui.setColor(ready ? 0xeeff9fbb : 0xbb8c6f78); canvas.drawRoundRect(rf, 16, 16, ui);
        if (!ready) { float prog = Math.min(1f, (now - lastManualMooMs) / 1800f); ui.setColor(0x55ff9fbb); rf.set(x+2, y+h-6, x+2+(w-4)*prog, y+h-2); canvas.drawRoundRect(rf, 2, 2, ui); }
        rim.setColor(0x99ffffff); rim.setStrokeWidth(1.4f); rf.set(x, y, x + w, y + h); canvas.drawRoundRect(rf, 16, 16, rim);
        label(canvas, ready ? "Mö!  ♪" : "Mö…", x + w/2f, y + 20, 13.5f, 0xff3e202b, true, Paint.Align.CENTER);
        label(canvas, T("MOO", "BÖĞÜR"), x + w/2f, y + 33, 8, 0xff5d3340, false, Paint.Align.CENTER);
        // Quick cow skin cycler on the meadow (also available as swatches in Garden Studio)
        float sx = 8, sw = 72;
        rf.set(sx, y, sx + sw, y + h); ui.setColor(0xc928343d); canvas.drawRoundRect(rf, 16, 16, ui);
        rim.setColor(0x66ffffff); rf.set(sx, y, sx + sw, y + h); canvas.drawRoundRect(rf, 16, 16, rim);
        rf.set(sx + 8, y + 11, sx + 28, y + 31); ui.setColor(skinPreviewColor(skin)); canvas.drawRoundRect(rf, 10, 10, ui);
        rim.setColor(0xff283230); rim.setStrokeWidth(1.2f); canvas.drawRoundRect(rf, 10, 10, rim);
        label(canvas, T("SKIN", "RENK"), sx + 48, y + 24, 9.5f, 0xffffffff, true, Paint.Align.CENTER);
        canvas.restore();
    }
    private static int skinPreviewColor(int s) { return new int[]{0xfff8f6ee, 0xffffefd2, 0xffc9936b, 0xffffdf73, 0xffffbfd5, 0xfffff5e8, 0xff39436e}[Math.max(0,Math.min(6,s))]; }

    private void drawGlassTab(Canvas canvas, int tab) {
        float s = getWidth() / (float)VW;
        canvas.save(); canvas.scale(s, s);
        if (tab == 1) { drawGardenPage(canvas); canvas.restore(); return; }
        canvas.drawBitmap(blurBgBmp, 0, 0, screenPaint);
        ui.setColor(0x99202c2c); canvas.drawRect(0, 0, VW, vh, ui);
        if (tab == 2) drawLevelsPage(canvas); else drawSettingsPage(canvas);
        canvas.restore();
    }

    private void drawGlassHeader(Canvas c, String title, String subtitle) {
        label(c, title, 20, 44, 21, 0xfff4fff9, true, Paint.Align.LEFT);
        label(c, subtitle, 20, 63, 10.5f, 0xffb8d8cb, false, Paint.Align.LEFT);
    }

    private float gardenSheetY() { return Math.min(276f, navPillY() - 252f); }
    private float gardenItemY(int i) { return gardenSheetY() + 96f + i * 48f; }
    private float gardenListTop() { return gardenSheetY() + 88f; }
    private float gardenListBottom() { return navPillY() - 12f; }
    private float gardenMaxScroll() {
        float end = gardenItemY(6) + 42f;
        return Math.max(0f, end - gardenListBottom());
    }

    private void drawGardenPage(Canvas c) {
        // Live meadow stays completely unblurred above the sheet for real-time preview & dragging.
        pill(c, 74, 12, 212, 25, T("DRAG PROPS IN PREVIEW", "ÖNİZLEMEDE PROP SÜRÜKLE"), 0xcc1d2b28, 0xffd8ffe9, 9.5f);
        float sy = gardenSheetY(), sb = gardenListBottom() + 6f;
        // Rounded Liquid Glass bottom sheet with blurred farm behind it only
        rf.set(10, sy - 6, 350, sb); Path sp = new Path(); sp.addRoundRect(rf, 24, 24, Path.Direction.CW);
        c.save(); c.clipPath(sp); c.drawBitmap(blurBgBmp, 0, 0, screenPaint); c.restore();
        rf.set(10, sy - 6, 350, sb); ui.setShader(new LinearGradient(0, sy, 0, sb, 0xc833404d, 0xeb1b222a, Shader.TileMode.CLAMP));
        c.drawRoundRect(rf, 24, 24, ui); ui.setShader(null);
        rim.setColor(0x88d8f7ff); rim.setStrokeWidth(1.3f); c.drawRoundRect(rf, 24, 24, rim);
        label(c, T("Cow & Farm Studio", "Sığır & Çiftlik Stüdyo"), 26, sy + 22, 14, 0xffffffff, true, Paint.Align.LEFT);
        label(c, skinName(skin), 334, sy + 22, 10.5f, 0xff9ff0c0, true, Paint.Align.RIGHT);

        // 7 color swatches: ring = selected, dim L = locked until level/score gate
        for (int i = 0; i < GameData.SKIN_COUNT; i++) {
            float cx = 34 + i * 48f, cy = sy + 52f; boolean unlocked = GameData.skinUnlocked(prefs, i);
            rf.set(cx - 14, cy - 14, cx + 14, cy + 14); ui.setColor(skinPreviewColor(i)); c.drawRoundRect(rf, 14, 14, ui);
            rim.setColor(skin == i ? 0xff8ff0b2 : 0x99ffffff); rim.setStrokeWidth(skin == i ? 3f : 1.2f); c.drawRoundRect(rf, 14, 14, rim);
            // Patch indicator dot
            rf.set(cx - 7, cy - 7, cx - 1, cy - 1); ui.setColor(new int[]{0xff202326,0xffb87b42,0xff5b341f,0xffd28e20,0xffe66f98,0xff24252b,0xff171b2e}[i]); c.drawRoundRect(rf, 3, 3, ui);
            if (!unlocked) { rf.set(cx - 14, cy - 14, cx + 14, cy + 14); ui.setColor(0x990b1015); c.drawRoundRect(rf, 14, 14, ui); label(c, "L" + GameData.skinLevels()[i], cx, cy + 3, 8.5f, 0xffffffff, true, Paint.Align.CENTER); }
        }
        label(c, GameData.skinUnlockLabel(skin, tr), 180, sy + 80, 8.5f, 0xffbad8cd, false, Paint.Align.CENTER);

        float lt = gardenListTop(), lb = gardenListBottom();
        c.save(); c.clipRect(12, lt, 348, lb); c.translate(0, -gardenScroll);
        String[] names = {T("Fence style", "Çit tipi"), T("Flower beds", "Çiçek tarhları"), T("Lamps", "Fenerler"), T("Blossom trees", "Çiçekli ağaçlar"), T("Barn variant", "Ahır modeli"), T("Ground theme", "Zemin teması"), T("Arrange preset", "Yerleşim düzeni")};
        String[] barnNames = {T("Red", "Kırmızı"), T("Teal", "Turkuaz"), T("Blue", "Mavi")};
        String[] themeNames = {T("Meadow", "Çayır"), T("Autumn", "Sonbahar"), T("Spring", "Bahar"), T("Frost", "Kış")};
        for (int i = 0; i < 7; i++) {
            float y = gardenItemY(i); glassCard(c, 20, y, 320, 42, 13);
            String val; int minLv = 1; boolean enabled = true;
            switch (i) {
                case 0: val = picket ? T("White Picket", "Beyaz Çit") : T("Rustic Rail", "Ahşap Çit"); break;
                case 1: val = beds ? T("ON", "AÇIK") : T("OFF", "KAPALI"); break;
                case 2: val = lamps ? T("ON", "AÇIK") : T("OFF", "KAPALI"); break;
                case 3: minLv = GameData.minLevelForBlossom(); enabled = level >= minLv; val = enabled ? (sakura ? T("ON", "AÇIK") : T("OFF", "KAPALI")) : "LV" + minLv; break;
                case 4: val = barnNames[barn]; minLv = 5; enabled = true; break;
                case 5: val = themeNames[theme]; break;
                default: val = T("Re-arrange", "Yeniden diz"); break;
            }
            label(c, names[i], 32, y + 18, 11, enabled ? 0xffffffff : 0x99ffffff, true, Paint.Align.LEFT);
            label(c, i < 4 ? (enabled ? T("Drag props in live preview", "Açıkken önizlemede sürükle") : T("Higher level reward", "Daha yüksek seviye ödülü")) : (i == 4 && level < 5 ? T("Blue barn unlocks at LV5", "Mavi ahır LV5'te açılır") : T("Cycles unlocked options", "Açık seçenekleri gezer")), 32, y + 32, 8.2f, 0xffb9d4ca, false, Paint.Align.LEFT);
            pill(c, 230, y + 8, 98, 26, val, !enabled ? 0x44ffffff : (i == 0 || i == 4 || i == 5 || i == 6 || (i == 1 && beds) || (i == 2 && lamps) || (i == 3 && sakura) ? 0x7753d494 : 0x44ffffff), 0xffffffff, val.length() > 11 ? 8f : 9.5f);
        }
        c.restore();
    }

    private String skinName(int s) {
        String[] en = {"Classic B&W", "Honey Cream", "Chocolate", "Golden", "Strawberry", "Calico", "Starry Night"};
        String[] tur = {"Klasik S/B", "Bal Kreması", "Çikolata", "Altın", "Çilek", "Calico", "Yıldızlı Gece"};
        return (tr ? tur : en)[Math.max(0, Math.min(6, s))];
    }

    private void drawRowSwatch(Canvas c, int i, float x, float y) {
        int col = new int[]{0xffff78a0, 0xffffcf60, 0xffffa8c4, 0xfff2ecdc, 0xff7ec96b, 0xff4e9b90}[i];
        rf.set(x, y, x + 20, y + 24); ui.setColor(col); c.drawRoundRect(rf, 6, 6, ui);
    }

    private void drawLevelsPage(Canvas c) {
        drawGlassHeader(c, T("Levels & Upgrades", "Seviye & Gelişim"), T("Earn XP and coins with every tap", "Her dokunuşta XP ve altın kazan"));
        glassCard(c, 16, 76, 328, 102, 18);
        pill(c, 28, 88, 78, 32, "LV " + level, 0xaa5ad392, 0xff10291b, 14);
        int need = GameData.xpNeeded(level); long power = tapPower();
        label(c, T("Level " + level + " Rancher", "Seviye " + level + " Çiftçi"), 118, 109, 14, 0xffffffff, true, Paint.Align.LEFT);
        rf.set(28, 132, 332, 148); ui.setColor(0x44ffffff); c.drawRoundRect(rf, 8, 8, ui);
        rf.set(28, 132, 28 + 304f * Math.min(1f, xp / (float)need), 148); ui.setColor(0xff68dfa0); c.drawRoundRect(rf, 8, 8, ui);
        label(c, T("XP " + xp + " / " + need + "  •  Base tap +" + power, "XP " + xp + " / " + need + "  •  Dokunuş +" + power), 28, 165, 10.5f, 0xffd2efe3, false, Paint.Align.LEFT);

        glassCard(c, 16, 188, 104, 58, 14); glassCard(c, 128, 188, 104, 58, 14); glassCard(c, 240, 188, 104, 58, 14);
        label(c, T("COINS", "ALTIN"), 68, 209, 9.5f, 0xffc2d8ce, true, Paint.Align.CENTER);
        label(c, fmt(coins), 68, 233, 15, 0xffffd86b, true, Paint.Align.CENTER);
        label(c, T("BEST", "REKOR"), 180, 209, 9.5f, 0xffc2d8ce, true, Paint.Align.CENTER);
        label(c, fmt(highScore), 180, 233, 15, 0xffffffff, true, Paint.Align.CENTER);
        label(c, T("COMBO MAX", "MAKS KOMBO"), 292, 209, 8.5f, 0xffc2d8ce, true, Paint.Align.CENTER);
        label(c, "X16", 292, 233, 15, 0xff9ff5bd, true, Paint.Align.CENTER);

        glassCard(c, 16, 256, 328, 76, 16);
        long cost = GameData.powerCost(powerLevel);
        label(c, T("Bell Power Upgrade", "Çan Gücü Geliştirmesi"), 28, 279, 12.5f, 0xffffffff, true, Paint.Align.LEFT);
        label(c, T("Lv " + powerLevel + "  •  +1 permanent points per tap", "Sv " + powerLevel + "  •  Kalıcı dokunuş gücü +1"), 28, 297, 9.5f, 0xffbdd8cd, false, Paint.Align.LEFT);
        boolean afford = coins >= cost;
        pill(c, 222, 269, 110, 44, cost + (tr ? " ALTIN" : " COINS"), afford ? 0xff68d896 : 0x44ffffff, afford ? 0xff10291b : 0xffd8e4df, 10.5f);

        label(c, T("Unlock roadmap (decor auto-saves)", "Ödül yol haritası (dekorlar kaydedilir)"), 20, 352, 11, 0xffd3efe4, true, Paint.Align.LEFT);
        String[] perks = {
            "LV3  •  " + T("Blossom trees + Chocolate skin", "Çiçek ağaçları + Çikolata rengi"),
            "LV5  •  " + T("Royal blue barn variant", "Kraliyet mavisi ahır"),
            "LV6  •  " + T("Golden cow + Autumn ground", "Altın inek + Sonbahar zemini"),
            "LV8  •  " + T("Strawberry cow + Spring theme", "Çilek inek + Bahar teması"),
            "LV10 •  " + T("Calico cow + Frost ground", "Calico inek + Kış zemini"),
            "LV12 •  " + T("Starry night-mode cow skin", "Yıldızlı gece modu derisi")};
        int[] lvs = {3,5,6,8,10,12};
        float rBottom = navPillY() - 10f, rStep = Math.max(19f, Math.min(27f, (rBottom - 354f - 22f) / 5f)), rH = rStep - 4f;
        for (int i=0;i<6;i++) {
            float y = 354f + i*rStep;
            glassCard(c, 18, y, 324, rH, 8);
            label(c, perks[i], 30, y + rH*0.69f, rH < 20 ? 9.3f : 10f, level >= lvs[i] ? 0xffffffff : 0x99ffffff, level >= lvs[i], Paint.Align.LEFT);
            label(c, level >= lvs[i] ? (tr ? "AÇIK" : "UNLOCKED") : "LV" + lvs[i], 332, y + rH*0.69f, 8.5f, level >= lvs[i] ? 0xff8ff0b2 : 0x88ffffff, true, Paint.Align.RIGHT);
        }
    }

    private float settingsItemY(int index) {
        float y = 82f;
        for (int i = 0; i < index; i++) y += SET_H[i] + 8f;
        return y;
    }
    private float settingsMaxScroll() {
        float end = settingsItemY(SET_H.length - 1) + SET_H[SET_H.length - 1];
        return Math.max(0f, end - (navPillY() - 10f));
    }

    private void drawSettingsPage(Canvas c) {
        drawGlassHeader(c, T("Liquid Glass Settings", "Liquid Glass Ayarlar"), T("Personalize sound, moo, feel & updates", "Ses, Mö, his ve güncellemeleri özelleştir"));
        canvasSaveClipTranslate(c);
        // Rows inside clip already transformed below via helper
        float[] ys = new float[SET_H.length]; for (int i=0;i<ys.length;i++) ys[i] = settingsItemY(i);
        drawSettingToggleRow(c, ys[0], SET_H[0], T("Language / Dil", "Language / Dil"), tr ? "TÜRKÇE" : "ENGLISH", true);
        drawSettingToggleRow(c, ys[1], SET_H[1], T("Red-switch thock", "Red-switch thock"), thockOn ? "ON" : "OFF", thockOn);
        drawSliderRow(c, ys[2], SET_H[2], T("Thock volume", "Thock ses seviyesi"), Math.round(thockVolume*100)+"%", thockVolume);
        drawSettingToggleRow(c, ys[3], SET_H[3], T("Moo sounds", "Mö sesleri"), mooOn ? "ON" : "OFF", mooOn);
        drawSliderRow(c, ys[4], SET_H[4], T("Moo cooldown (slider)", "Mö bekleme süresi (kaydır)"), String.format(java.util.Locale.US,"%.1fs",mooCooldownSec), (mooCooldownSec-3f)/17f);
        drawSettingToggleRow(c, ys[5], SET_H[5], T("Haptics", "Titreşim"), hapticsOn ? "ON" : "OFF", hapticsOn);
        drawSettingToggleRow(c, ys[6], SET_H[6], T("Particles / juice", "Parçacık / efektler"), effectsOn ? "ON" : "OFF", effectsOn);
        boolean confirm = System.currentTimeMillis() < confirmResetUntil;
        drawSettingToggleRow(c, ys[7], SET_H[7], T("Reset all progress", "Tüm ilerlemeyi sıfırla"), confirm ? T("SURE?", "EMİN Mİ?") : T("RESET", "SIFIRLA"), false);
        drawSettingToggleRow(c, ys[8], SET_H[8], T("Check OTA update", "OTA güncelleme denetle"), T("CHECK", "KONTROL"), true);
        String shortUrl = getUpdateUrl().replace("https://", "");
        if (shortUrl.length() > 26) shortUrl = shortUrl.substring(0, 25) + "…";
        drawSettingToggleRow(c, ys[9], SET_H[9], T("Manifest URL", "Manifest adresi"), shortUrl, false, 7.5f);

        float ay = ys[10];
        glassCard(c, 18, ay, 324, SET_H[10], 18);
        label(c, "ABOUT / HAKKINDA", 32, ay + 25, 10, 0xff9ff0c0, true, Paint.Align.LEFT);
        label(c, T("Moo Meadow 1.2.2  •  Pixel tapper with OTA", "Moo Meadow 1.2.2  •  OTA destekli piksel oyunu"), 32, ay + 45, 10.5f, 0xffe4f2ec, false, Paint.Align.LEFT);
        label(c, CREDIT, 32, ay + 71, 13.5f, 0xffffffff, true, Paint.Align.LEFT);
        label(c, T("Offline play • 10 synced widgets • x16 combo", "Çevrimdışı oyun • 10 senkron widget • x16 kombo"), 32, ay + 92, 9.5f, 0xffb8d8cb, false, Paint.Align.LEFT);
        // Restore clip/translate
        c.restore();
    }
    private void canvasSaveClipTranslate(Canvas c) {
        c.save(); c.clipRect(10, 72, 350, navPillY() - 8f); c.translate(0, -settingsScroll);
    }

    private void drawSettingToggleRow(Canvas c, float y, float h, String title, String value, boolean on) { drawSettingToggleRow(c, y, h, title, value, on, 10.5f); }
    private void drawSettingToggleRow(Canvas c, float y, float h, String title, String value, boolean on, float vs) {
        glassCard(c, 18, y, 324, h, 15);
        label(c, title, 32, y + h / 2f + 4.5f, title.length() > 21 ? 11 : 12, 0xffffffff, true, Paint.Align.LEFT);
        int bg = on ? 0x7737c98b : 0x44ffffff;
        pill(c, 226, y + (h - 30) / 2f, 102, 30, value, bg, 0xffffffff, vs);
    }
    private void drawSliderRow(Canvas c, float y, float h, String title, String value, float frac) {
        glassCard(c, 18, y, 324, h, 15);
        label(c, title, 32, y + 20, 11.5f, 0xffffffff, true, Paint.Align.LEFT);
        label(c, value, 326, y + 20, 11.5f, 0xff9ff0c0, true, Paint.Align.RIGHT);
        float x0 = 42, x1 = 318, ty = y + 39;
        rf.set(x0, ty - 3, x1, ty + 3); ui.setColor(0x44ffffff); c.drawRoundRect(rf, 4, 4, ui);
        float tx = x0 + (x1 - x0) * Math.max(0f, Math.min(1f, frac));
        rf.set(x0, ty - 3, tx, ty + 3); ui.setColor(0xff63dca0); c.drawRoundRect(rf, 4, 4, ui);
        rf.set(tx - 7, ty - 7, tx + 7, ty + 7); ui.setColor(0xfff2fff8); c.drawRoundRect(rf, 7, 7, ui);
        rim.setColor(0xff63dca0); rim.setStrokeWidth(2f); c.drawRoundRect(rf, 7, 7, rim);
    }

    private void drawToast(Canvas canvas) {
        if (System.currentTimeMillis() > toastUntil || toastText == null) return;
        float s = getWidth() / (float)VW; canvas.save(); canvas.scale(s, s);
        pill(canvas, 48, vh - 118, 264, 34, toastText, 0xe62a353d, 0xffffffff, 11); canvas.restore();
    }
    private String toastText = ""; private long toastUntil = 0L;
    private void toast(String s) { toastText = s; toastUntil = System.currentTimeMillis() + 2200L; postInvalidate(); }

    // ---------------- Play Store-style OTA bottom sheet ----------------
    private float sheetTop() { return vh * 0.25f; }
    private void drawOtaSheet(Canvas canvas) {
        float s = getWidth() / (float)VW;
        canvas.save(); canvas.scale(s, s);
        ui.setShader(null); ui.setColor(0x99000000); canvas.drawRect(0, 0, VW, vh, ui);
        float top = sheetTop(), bottom = vh - 8, h = bottom - top;
        rf.set(8, top, 352, bottom); ui.setColor(0xfffbfcf8); cDraw(canvas, rf, 26);
        rim.setColor(0x22000000); rim.setStrokeWidth(1.2f); canvas.drawRoundRect(rf, 26, 26, rim);
        // Play-style green icon + close X
        rf.set(26, top + 20, 68, top + 62); ui.setColor(0xff1b8a5a); cDraw(canvas, rf, 13);
        Path tri = new Path(); tri.moveTo(41, top + 31); tri.lineTo(41, top + 51); tri.lineTo(56, top + 41); tri.close();
        ui.setColor(0xffffffff); canvas.drawPath(tri, ui);
        rf.set(308, top + 18, 340, top + 50); ui.setColor(0xffedf1ee); cDraw(canvas, rf, 16);
        label(canvas, "X", 324, top + 39, 13, 0xff536158, true, Paint.Align.CENTER);

        String title = otaState.equals("available") || otaState.equals("downloading") || otaState.equals("ready") ? T("New version available", "Yeni sürüm mevcut") : T("Software update", "Sistem güncellemesi");
        label(canvas, title, 80, top + 39, 17, 0xff17241d, true, Paint.Align.LEFT);
        label(canvas, T("Moo Meadow • Elyntr47/MooMeadow Releases", "Moo Meadow • Elyntr47/MooMeadow Releases"), 80, top + 56, 9.5f, 0xff65746b, false, Paint.Align.LEFT);

        if (otaState.equals("checking")) {
            float cx = VW / 2f, cy = top + 152;
            ui.setColor(0xff1b8a5a); rim.setColor(0xff1b8a5a); rim.setStyle(Paint.Style.STROKE); rim.setStrokeWidth(6f);
            canvas.drawArc(cx - 22, cy - 22, cx + 22, cy + 22, (clock * 260f) % 360f, 250f, false, rim); rim.setStyle(Paint.Style.STROKE);
            label(canvas, T("Checking for updates…", "Güncellemeler denetleniyor…"), cx, cy + 46, 13, 0xff34443b, false, Paint.Align.CENTER);
            label(canvas, otaMessage.isEmpty() ? "" : otaMessage, cx, cy + 68, 10, 0xff6b7b71, false, Paint.Align.CENTER);
        } else if (otaState.equals("available") || otaState.equals("downloading") || otaState.equals("ready")) {
            if (otaInfo != null) {
                label(canvas, "v" + otaInfo.versionName + "  (" + otaInfo.versionCode + ")", 28, top + 92, 14, 0xff1b6e47, true, Paint.Align.LEFT);
                label(canvas, T("Version code " + otaInfo.versionCode + "  •  SHA-256 verified", "Sürüm kodu " + otaInfo.versionCode + "  •  SHA-256 doğrulamalı"), 28, top + 109, 9.5f, 0xff66756c, false, Paint.Align.LEFT);
                rf.set(24, top + 120, 336, top + 222); ui.setColor(0xfff1f4f2); cDraw(canvas, rf, 14);
                label(canvas, T("WHAT'S NEW", "YENİLİKLER"), 36, top + 140, 9.5f, 0xff3e5c4c, true, Paint.Align.LEFT);
                String log = (tr && otaInfo.changelogTr != null && !otaInfo.changelogTr.isEmpty()) ? otaInfo.changelogTr : otaInfo.changelogEn;
                if (log == null || log.isEmpty()) log = "Moo Meadow update";
                drawWrapped(canvas, log, 36, top + 158, 288, 15f, 4);
            }
            if (otaState.equals("downloading")) {
                drawProgress(canvas, top + 248, otaProgress);
            } else if (otaState.equals("ready")) {
                label(canvas, T("✓ Download complete • SHA-256 verified", "✓ İndirme tamam • SHA-256 doğrulandı"), 28, top + 256, 11.5f, 0xff188354, true, Paint.Align.LEFT);
            }
        } else if (otaState.equals("uptodate")) {
            pill(canvas, 138, top + 104, 84, 52, "✓", 0xffdcf5e7, 0xff1b8a5a, 26);
            label(canvas, T("You're up to date", "Uygulamanız güncel"), VW / 2f, top + 188, 16, 0xff23352b, true, Paint.Align.CENTER);
            label(canvas, otaMessage.replace("UP_TO_DATE:", "v"), VW / 2f, top + 210, 11, 0xff68776e, false, Paint.Align.CENTER);
        } else {
            label(canvas, T("Update check failed", "Güncelleme denetimi başarısız"), 28, top + 106, 15, 0xffb34734, true, Paint.Align.LEFT);
            drawWrapped(canvas, otaMessage, 28, top + 130, 304, 16f, 6);
            label(canvas, T("Tip: host update.json in a GitHub Release.", "İpucu: update.json dosyasını GitHub Release'a yükleyin."), 28, top + 244, 9.5f, 0xff69776e, false, Paint.Align.LEFT);
        }

        float py = vh - 118, sy = vh - 64;
        String primary;
        if (otaState.equals("available")) primary = T("Download", "İndir");
        else if (otaState.equals("ready")) primary = T("Install", "Yükle");
        else if (otaState.equals("downloading")) primary = T("Downloading…", "İndiriliyor…");
        else if (otaState.equals("error")) primary = T("Retry", "Tekrar dene");
        else primary = T("Close", "Kapat");
        pill(canvas, 24, py, 312, 46, primary, otaState.equals("downloading") ? 0xffd6ddd8 : 0xff1b8a5a, 0xffffffff, 14);
        pill(canvas, 90, sy, 180, 32, T("Close", "Kapat"), 0xffedf1ee, 0xff48574e, 11);
        canvas.restore();
    }
    private void cDraw(Canvas c, RectF r, float rad) { c.drawRoundRect(r, rad, rad, ui); }
    private void drawProgress(Canvas c, float y, int progress) {
        label(c, progress >= 0 ? "%" + progress : T("Downloading…", "İndiriliyor…"), 28, y - 8, 11, 0xff2b5d44, true, Paint.Align.LEFT);
        rf.set(28, y + 4, 332, y + 16); ui.setColor(0xffdfe7e2); cDraw(c, rf, 6);
        float frac = progress >= 0 ? progress / 100f : (0.25f + 0.5f * (float)Math.abs(Math.sin(clock * 2.5)));
        rf.set(28, y + 4, 28 + 304 * Math.min(1f, frac), y + 16); ui.setColor(0xff1b8a5a); cDraw(c, rf, 6);
    }
    private void drawWrapped(Canvas c, String text, float x, float y, float maxW, float lh, int maxLines) {
        ui.setTypeface(fReg); ui.setTextSize(10.5f); ui.setColor(0xff36453c); ui.setTextAlign(Paint.Align.LEFT);
        String[] words = text.replace('\n', ' ').split(" ");
        String line = ""; int row = 0;
        for (String w : words) {
            String next = line.isEmpty() ? w : line + " " + w;
            if (ui.measureText(next) > maxW && !line.isEmpty()) {
                if (row >= maxLines - 1) { c.drawText(line + "…", x, y + row * lh, ui); return; }
                c.drawText(line, x, y + row * lh, ui); row++; line = w;
            } else line = next;
        }
        if (row < maxLines) c.drawText(line, x, y + row * lh, ui);
    }

    // ---------------- Touch handling ----------------
    @Override public boolean onTouchEvent(MotionEvent e) {
        int act = e.getActionMasked();
        float vx = e.getX() * VW / Math.max(1, getWidth());
        float vy = e.getY() * vh / Math.max(1, getHeight());
        if (otaOpen) {
            if (act == MotionEvent.ACTION_DOWN) handleOtaTap(vx, vy);
            return true;
        }
        float pillY = navPillY();
        if (act == MotionEvent.ACTION_DOWN && vy >= pillY - 8f) {
            if (vy <= pillY + 60f && vx >= 28 && vx <= 332) {
                int idx = Math.max(0, Math.min(3, Math.round((vx - 68f) / 76f)));
                activeTab = idx; draggingSlider = 0; draggingProp = -1; touchMoved = false;
                if (splashTime < 2.35f) splashTime = 2.35f;
                sound.playThock(thockOn, thockVolume); vibrateTap();
                // Start drag/scrub state for the pill
                draggingPill = true;
                pillDragX = (vx - 68f) % 76f; // initialize offset within tab segment
                return true;
            }
            // If pressed outside pill but within safe area, reset drag state
            draggingPill = false;
            return true; // consume safe-area space around/under the floating capsule
        }
        // Handle horizontal drag on the pill for tab switching
        if (draggingPill && act == MotionEvent.ACTION_MOVE) {
            float relVx = vx - 68f;
            // Calculate which tab segment we're in (0-3)
            int targetIdx = Math.max(0, Math.min(3, (int)Math.round(relVx / 76f)));
            // Smooth drag offset with spring physics
            pillDragX = relVx - (targetIdx * 76f);
            // Clamp drag offset to ±24f (half a tab width on each side)
            pillDragX = Math.max(-38f, Math.min(38f, pillDragX));
            // Snap to tab if drag exceeds threshold
            if (Math.abs(pillDragX) > 30f) {
                activeTab = targetIdx;
                draggingPill = false; // stop drag, let spring logic settle
                pillDragX = 0f;
                sound.playThock(thockOn, thockVolume); vibrateTap();
            }
            return true;
        }
        // Release handling: if was dragging, spring back to center or stay
        if (draggingPill && (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL)) {
            // Spring to nearest tab center
            float targetX = 68f + (activeTab * 76f);
            float dx = targetX - (68f + pillDragX);
            pillDragX += dx * 0.3f; // spring decay
            pillDragX = Math.max(-38f, Math.min(38f, pillDragX));
            if (Math.abs(pillDragX) < 5f) {
                pillDragX = 0f;
            }
            draggingPill = false;
            postInvalidate();
            return true;
        }
        if (activeTab == 3) { handleSettingsTouch(act, vx, vy); return true; }
        if (activeTab == 1) { handleGardenTouch(act, vx, vy); return true; }
        if (activeTab == 2) { if (act == MotionEvent.ACTION_DOWN) handleLevelsTap(vx, vy); return true; }

        if (act != MotionEvent.ACTION_DOWN && act != MotionEvent.ACTION_POINTER_DOWN) return true;
        if (splashTime < 2.35f) splashTime = 2.35f;
        if (vy >= 8 && vy <= 48) {
            if (vx >= 242 && vx <= 292) { thockOn = !thockOn; prefs.edit().putBoolean("thock_on", thockOn).apply(); if (thockOn) sound.playThock(true, thockVolume); vibrateTap(); return true; }
            if (vx >= 294 && vx <= 355) { tr = !tr; prefs.edit().putInt("lang_tr", tr ? 1 : 0).apply(); sound.playThock(thockOn, thockVolume); postInvalidate(); return true; }
        }
        float fy = navPillY() - 54f;
        if (vx >= 250 && vx <= 355 && vy >= fy && vy <= fy + 44) { manualMoo(vx, vy); return true; }
        if (vx >= 6 && vx <= 82 && vy >= fy && vy <= fy + 44) { cycleFarmSkin(); return true; }
        doTap(vx, vy);
        return true;
    }

    private void doTap(float x, float y) {
        long now = System.currentTimeMillis();
        streak = (now - lastTapMs < comboWindow() * 1000L) ? streak + 1 : 1;
        lastTapMs = now; comboLeft = comboWindow(); lastMult = mult;
        mult = Math.min(16, 1 + (streak - 1) / 3);
        long gained = mult * tapPower();
        int oldLevel = level;
        int xpGain = 1 + Math.min(4, (mult - 1) / 4);
        GameData.addReward(prefs, gained, xpGain);
        syncFromPrefs();
        widgetDirty = true;
        if (level > oldLevel) {
            levelBannerLevel = level; bannerLeft = 2.5f;
            if (mooOn) { sound.playMoo(); lastMooMs = now; }
        }
        squashAge = 0f; happyLeft = 0.28f;
        if (effectsOn) {
            int count = 4 + Math.min(10, mult / 2);
            for (int i = 0; i < count; i++) addParticle(x + rng.nextInt(22) - 11, y + 4, 0);
            for (int i = 0; i < 2 + mult / 5; i++) addParticle(x + rng.nextInt(24) - 12, y, 1);
            addFloat(x, Math.max(94f, Math.min(navPillY() - 70f, y - 28)), "+" + gained + (mult > 1 ? " X" + mult : ""), mult >= 4 ? 3 : 2);
            if (mult > lastMult) bannerLeft = Math.max(bannerLeft, 0.85f);
        }
        sound.playThock(thockOn, thockVolume); vibrateTap();

        float elapsed = now - lastMooMs;
        boolean cooldownMoo = elapsed >= cooldownMs();
        boolean milestoneMoo = mooOn && mult > lastMult && (mult == 2 || mult % 4 == 0) && elapsed >= Math.min(2600f, cooldownMs() * 0.45f);
        if (mooOn && (cooldownMoo || milestoneMoo)) { sound.playMoo(); lastMooMs = now; }
    }

    private void manualMoo(float x, float y) {
        long now = System.currentTimeMillis();
        if (now - lastManualMooMs < 1800L) { toast(T("Moo is resting for a moment", "Mö biraz nefesleniyor")); return; }
        lastManualMooMs = now; lastMooMs = now; happyLeft = 0.45f;
        sound.playMoo(); vibrateTap();
        if (effectsOn) { for (int i=0;i<7;i++) addParticle(160 + rng.nextInt(40), vh*0.56f - 95, 1); addFloat(VW/2f, vh*0.56f - 160, tr ? "MÖ!" : "MOO!", 3); }
    }

    private void cycleFarmSkin() {
        int next = skin;
        for (int step = 1; step <= GameData.SKIN_COUNT; step++) {
            int cand = (skin + step) % GameData.SKIN_COUNT;
            if (GameData.skinUnlocked(prefs, cand)) { next = cand; break; }
        }
        prefs.edit().putInt("cow_skin", next).apply(); syncFromPrefs();
        pushWidgets(System.currentTimeMillis());
        toast(skinName(next)); sound.playThock(thockOn, thockVolume); vibrateTap();
    }

    private int propPrefX(int code) {
        switch (code) {
            case 1: return prefs.getInt("bed1x", 18); case 2: return prefs.getInt("bed2x", 282);
            case 3: return prefs.getInt("lamp1x", 52); case 4: return prefs.getInt("lamp2x", 182); case 5: return prefs.getInt("lamp3x", 308);
            case 6: return prefs.getInt("sak1x", 122); default: return prefs.getInt("sak2x", 272);
        }
    }
    private int propPrefY(int code) {
        switch (code) {
            case 1: return prefs.getInt("bed1y", 214); case 2: return prefs.getInt("bed2y", 226);
            case 3: return prefs.getInt("lamp1y", 116); case 4: return prefs.getInt("lamp2y", 114); case 5: return prefs.getInt("lamp3y", 116);
            case 6: return prefs.getInt("sak1y", 112); default: return prefs.getInt("sak2y", 114);
        }
    }
    private String propKeyX(int code) { switch (code) { case 1:return "bed1x"; case 2:return "bed2x"; case 3:return "lamp1x"; case 4:return "lamp2x"; case 5:return "lamp3x"; case 6:return "sak1x"; default:return "sak2x"; } }
    private String propKeyY(int code) { switch (code) { case 1:return "bed1y"; case 2:return "bed2y"; case 3:return "lamp1y"; case 4:return "lamp2y"; case 5:return "lamp3y"; case 6:return "sak1y"; default:return "sak2y"; } }

    private int findPropAt(float x, float y) {
        if (lamps) {
            for (int i = 3; i <= 5; i++) { int px = propPrefX(i), py = propPrefY(i); if (x >= px-14 && x <= px+16 && y >= py-8 && y <= py+36) return i; }
        }
        if (beds) {
            for (int i = 1; i <= 2; i++) { int px = propPrefX(i), py = propPrefY(i); if (x >= px-5 && x <= px+63 && y >= py-10 && y <= py+22) return i; }
        }
        if (sakura) {
            for (int i = 6; i <= 7; i++) { int px = propPrefX(i), py = propPrefY(i); if (x >= px-30 && x <= px+38 && y >= py-28 && y <= py+28) return i; }
        }
        return -1;
    }

    private void handleGardenTouch(int act, float vx, float vy) {
        if (act == MotionEvent.ACTION_DOWN) {
            draggingProp = -1; touchDownVirtualY = 0f;
            if (vy < gardenSheetY() - 6f) {
                int hit = findPropAt(vx, vy);
                if (hit > 0) { draggingProp = hit; propOffsetX = propPrefX(hit) - vx; propOffsetY = propPrefY(hit) - vy; }
                return;
            }
            float sy = gardenSheetY();
            if (vy >= sy + 34f && vy <= sy + 70f) {
                int idx = Math.round((vx - 34f) / 48f);
                if (idx >= 0 && idx < GameData.SKIN_COUNT && Math.abs(vx - (34 + idx*48f)) <= 23f) { selectSkin(idx); return; }
            }
            if (vy >= gardenListTop() && vy <= gardenListBottom()) {
                touchStartY = vy; scrollStart = gardenScroll; touchDownVirtualY = vy + gardenScroll; touchMoved = false;
            }
            return;
        }
        if (act == MotionEvent.ACTION_MOVE) {
            if (draggingProp > 0) {
                float nx = vx + propOffsetX, ny = vy + propOffsetY;
                if (draggingProp <= 2) { nx = Math.max(0, Math.min(VW-58, nx)); ny = Math.max(155, Math.min(gardenSheetY()-34, ny)); }
                else if (draggingProp <= 5) { nx = Math.max(10, Math.min(VW-24, nx)); ny = Math.max(92, Math.min(gardenSheetY()-44, ny)); }
                else { nx = Math.max(36, Math.min(VW-40, nx)); ny = Math.max(100, Math.min(gardenSheetY()-40, ny)); }
                prefs.edit().putInt(propKeyX(draggingProp), Math.round(nx)).putInt(propKeyY(draggingProp), Math.round(ny)).apply();
                postInvalidate(); return;
            }
            float dy = vy - touchStartY;
            if (Math.abs(dy) > 7f) touchMoved = true;
            if (touchMoved) { gardenScroll = Math.max(0f, Math.min(gardenMaxScroll(), scrollStart - dy)); postInvalidate(); }
            return;
        }
        if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
            if (draggingProp > 0) { draggingProp = -1; pushWidgets(System.currentTimeMillis()); return; }
            if (act == MotionEvent.ACTION_UP && !touchMoved && touchDownVirtualY > 0) handleGardenListTap(vx, touchDownVirtualY);
            touchDownVirtualY = 0;
        }
    }

    private void selectSkin(int idx) {
        if (!GameData.skinUnlocked(prefs, idx)) { toast(GameData.skinUnlockLabel(idx, tr)); sound.playThock(false, thockVolume); return; }
        prefs.edit().putInt("cow_skin", idx).apply(); syncFromPrefs(); pushWidgets(System.currentTimeMillis());
        happyLeft = 0.3f; sound.playThock(thockOn, thockVolume); vibrateTap(); toast(skinName(idx));
    }

    private void handleGardenListTap(float vx, float contentY) {
        for (int i = 0; i < 7; i++) {
            float y = gardenItemY(i);
            if (contentY < y || contentY > y + 42f) continue;
            SharedPreferences.Editor e = prefs.edit();
            if (i == 0) e.putBoolean("decor_picket", !picket);
            else if (i == 1) e.putBoolean("decor_beds", !beds);
            else if (i == 2) e.putBoolean("decor_lamps", !lamps);
            else if (i == 3) {
                if (level < GameData.minLevelForBlossom()) { toast("LV" + GameData.minLevelForBlossom() + " • " + T("level required", "seviye gerekli")); return; }
                e.putBoolean("decor_sakura", !sakura);
            } else if (i == 4) {
                int next = barn;
                for (int st = 1; st <= 3; st++) { int cand = (barn + st) % 3; if (level >= GameData.minLevelForBarn(cand)) { next = cand; break; } }
                e.putInt("barn_variant", next);
            } else if (i == 5) {
                int next = theme;
                for (int st = 1; st <= 4; st++) { int cand = (theme + st) % 4; if (level >= GameData.minLevelForTheme(cand)) { next = cand; break; } }
                e.putInt("theme", next);
            } else {
                int preset = (prefs.getInt("layout_preset", 0) + 1) % 2;
                FarmDecor.applyPreset(prefs, preset); e.putInt("layout_preset", preset);
            }
            e.apply(); syncFromPrefs(); pushWidgets(System.currentTimeMillis());
            sound.playThock(thockOn, thockVolume); vibrateTap(); return;
        }
    }

    private void handleLevelsTap(float vx, float vy) {
        if (vy >= 256 && vy <= 332) {
            long cost = GameData.powerCost(powerLevel);
            if (coins < cost) { toast(T("Not enough coins (" + cost + ")", "Yeterli altın yok (" + cost + ")")); return; }
            powerLevel++; prefs.edit().putLong("coins", coins - cost).putInt("power_level", powerLevel).apply();
            syncFromPrefs(); pushWidgets(System.currentTimeMillis());
            sound.playThock(thockOn, thockVolume); vibrateTap();
            if (effectsOn) { for (int i=0;i<12;i++) addParticle(180, 290, i%2); }
        }
    }

    private void handleSettingsTouch(int act, float vx, float vy) {
        if (act == MotionEvent.ACTION_DOWN) {
            touchStartY = vy; scrollStart = settingsScroll; touchDownVirtualY = vy + settingsScroll; touchMoved = false;
            float y2 = settingsItemY(2) + 39 - settingsScroll, y4 = settingsItemY(4) + 39 - settingsScroll;
            if (Math.abs(vy - y2) <= 18f && vx >= 30 && vx <= 330) { draggingSlider = 1; setVolumeFromX(vx); }
            else if (Math.abs(vy - y4) <= 18f && vx >= 30 && vx <= 330) { draggingSlider = 2; setCooldownFromX(vx); }
            return;
        }
        if (act == MotionEvent.ACTION_MOVE) {
            if (draggingSlider == 1) { setVolumeFromX(vx); postInvalidate(); return; }
            if (draggingSlider == 2) { setCooldownFromX(vx); postInvalidate(); return; }
            float dy = vy - touchStartY;
            if (Math.abs(dy) > 7f) touchMoved = true;
            if (touchMoved) { settingsScroll = Math.max(0f, Math.min(settingsMaxScroll(), scrollStart - dy)); postInvalidate(); }
            return;
        }
        if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
            if (act == MotionEvent.ACTION_UP && !touchMoved && draggingSlider == 0) handleSettingsTap(vx, touchDownVirtualY);
            draggingSlider = 0;
        }
    }
    private void setVolumeFromX(float vx) {
        thockVolume = Math.max(0.1f, Math.min(1f, (vx - 42f) / 276f));
        prefs.edit().putFloat("thock_volume", thockVolume).apply();
    }
    private void setCooldownFromX(float vx) {
        mooCooldownSec = Math.round((3f + (vx - 42f) / 276f * 17f) * 10f) / 10f;
        mooCooldownSec = Math.max(3f, Math.min(20f, mooCooldownSec));
        prefs.edit().putFloat("moo_cooldown", mooCooldownSec).apply();
    }

    private void handleSettingsTap(float vx, float contentY) {
        long now = System.currentTimeMillis();
        for (int i = 0; i < SET_H.length; i++) {
            float y = settingsItemY(i);
            if (contentY < y || contentY > y + SET_H[i]) continue;
            switch (i) {
                case 0: tr = !tr; prefs.edit().putInt("lang_tr", tr ? 1 : 0).apply(); break;
                case 1: thockOn = !thockOn; prefs.edit().putBoolean("thock_on", thockOn).apply(); break;
                case 2: setVolumeFromX(vx); break;
                case 3: mooOn = !mooOn; prefs.edit().putBoolean("moo_on", mooOn).apply(); break;
                case 4: setCooldownFromX(vx); break;
                case 5: hapticsOn = !hapticsOn; prefs.edit().putBoolean("haptics", hapticsOn).apply(); break;
                case 6: effectsOn = !effectsOn; prefs.edit().putBoolean("effects", effectsOn).apply(); if (!effectsOn) { pc = 0; fc = 0; } break;
                case 7:
                    if (now < confirmResetUntil) { GameData.resetProgress(prefs); confirmResetUntil = 0; resetSessionCombo(); syncFromPrefs(); pushWidgets(now); toast(T("Progress reset", "İlerleme sıfırlandı")); }
                    else confirmResetUntil = now + 3500L;
                    break;
                case 8: startOtaCheck(); break;
                case 9: openManifestUrlDialog(); break;
                default: break;
            }
            sound.playThock(thockOn, thockVolume); vibrateTap(); postInvalidate(); return;
        }
    }
    private void resetSessionCombo() { streak = 0; mult = 1; comboLeft = 0; score = 0; coins = 0; }

    private String getUpdateUrl() {
        String u = prefs.getString("update_url", UpdateManager.DEFAULT_URL);
        if (u.contains("enessayar/moo-meadow")) { prefs.edit().putString("update_url", UpdateManager.DEFAULT_URL).apply(); return UpdateManager.DEFAULT_URL; }
        return u;
    }

    private void openManifestUrlDialog() {
        AlertDialog.Builder b = new AlertDialog.Builder(getContext());
        b.setTitle(T("HTTPS update manifest URL", "HTTPS güncelleme manifest adresi"));
        final EditText input = new EditText(getContext()); input.setSingleLine(true);
        input.setText(getUpdateUrl());
        b.setView(input);
        b.setPositiveButton(T("Save", "Kaydet"), (d, w) -> {
            String u = input.getText().toString().trim();
            if (u.startsWith("https://")) { prefs.edit().putString("update_url", u).apply(); toast(T("Manifest URL saved", "Manifest adresi kaydedildi")); }
            else toast(T("Only HTTPS URLs are allowed", "Yalnızca HTTPS adresi kullanılabilir"));
        });
        b.setNegativeButton(T("Cancel", "Vazgeç"), null); b.show();
    }

    // ---------------- OTA callbacks & actions ----------------
    void startOtaCheck() {
        otaOpen = true; otaProgress = 0; otaMessage = T("Contacting release server…", "Sunucuya bağlanılıyor…");
        updater.check(getContext(), getUpdateUrl(), this);
        postInvalidate();
    }
    private void handleOtaTap(float vx, float vy) {
        float top = sheetTop();
        if (vx >= 304 && vx <= 344 && vy >= top + 14 && vy <= top + 54) { closeOta(); return; }
        if (vy >= vh - 64 && vy <= vh - 30) { closeOta(); return; }
        if (vy >= vh - 118 && vy <= vh - 68) {
            if (otaState.equals("available") && otaInfo != null) {
                otaState = "downloading"; otaProgress = 0; updater.download(getContext(), otaInfo, this); postInvalidate();
            } else if (otaState.equals("ready")) tryInstall();
            else if (otaState.equals("error") || otaState.equals("uptodate")) { if (otaState.equals("error")) startOtaCheck(); else closeOta(); }
            else if (otaState.equals("idle")) closeOta();
        }
    }
    private void closeOta() { if (otaState.equals("downloading") || otaState.equals("checking")) updater.cancel(); otaOpen = false; postInvalidate(); }
    private void tryInstall() {
        if (Build.VERSION.SDK_INT >= 26 && !getContext().getPackageManager().canRequestPackageInstalls()) {
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getContext().getPackageName())).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                getContext().startActivity(i);
                toast(T("Allow installs, then tap Install again", "İzni açın, sonra Yükle'ye dokunun"));
            } catch (Exception e) { toast("Cannot open install settings"); }
            return;
        }
        try { updater.install(getContext()); }
        catch (Exception e) { otaState = "error"; otaMessage = e.getMessage() == null ? "Installer unavailable" : e.getMessage(); postInvalidate(); }
    }

    @Override public void onChecking() { otaState = "checking"; postInvalidate(); }
    @Override public void onFound(UpdateManager.ReleaseInfo info) { otaInfo = info; otaState = "available"; otaOpen = true; postInvalidate(); }
    @Override public void onProgress(int percent) { otaProgress = percent; postInvalidate(); }
    @Override public void onReady() { otaProgress = 100; otaState = "ready"; postInvalidate(); }
    @Override public void onError(String message) {
        if (message != null && message.startsWith("UP_TO_DATE:")) { otaState = "uptodate"; otaMessage = message; }
        else if ("Cancelled".equals(message)) { otaState = "idle"; otaOpen = false; }
        else { otaState = "error"; otaMessage = message == null ? "Unknown error" : message; }
        postInvalidate();
    }

    boolean handleBack() {
        if (otaOpen) { closeOta(); return true; }
        if (activeTab != 0) { activeTab = 0; return true; }
        return false;
    }
    private void vibrateTap() {
        if (!hapticsOn || vibrator == null || !vibrator.hasVibrator()) return;
        try { if (Build.VERSION.SDK_INT >= 26) vibrator.vibrate(VibrationEffect.createOneShot(12L, 60)); else vibrator.vibrate(12L); } catch (Exception ignored) {}
    }
    void resumeGame() { syncFromPrefs(); running = true; lastFrameNanos = 0L; postInvalidateOnAnimation(); }
    void pauseGame() { running = false; pushWidgets(System.currentTimeMillis()); }
    void release() { running = false; updater.cancel(); sound.release(); }
}
