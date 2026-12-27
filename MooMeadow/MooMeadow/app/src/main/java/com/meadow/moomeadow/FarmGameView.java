package com.meadow.moomeadow;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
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
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.widget.EditText;
import java.net.URL;
import java.util.Locale;
import java.util.Random;

public class FarmGameView extends View implements UpdateManager.Listener {
    private static final int VW = 360, MAX_PARTICLES = 110, MAX_FLOATS = 24;
    private static final float INTRO_DURATION = 2.35f;
    private static final String CREDIT = "Yapan kişi: Enes Sayar";
    private static final String VERSION_NAME = "1.3.1";
    private static final float[] TAB_CENTERS = {68f, 144f, 220f, 296f};

    private final Paint p = new Paint();
    private final Paint spritePaint = new Paint();
    private final Paint screenPaint = new Paint();
    private final Paint ui = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect dstCow = new Rect(), tmpSrc = new Rect();
    private final RectF rf = new RectF(), tmpDst = new RectF();
    private final Path clipPath = new Path();
    private final Typeface fReg = Typeface.create("sans-serif", Typeface.NORMAL);
    private final Typeface fBold = Typeface.create("sans-serif", Typeface.BOLD);
    private final Random rng = new Random();
    private final SharedPreferences prefs;
    private final SoundEngine sound;
    private final Vibrator vibrator;
    private final UpdateManager updater = new UpdateManager();

    private Bitmap screenBmp, bgBmp, blurBgBmp, cowBmp, frostNoiseBmp;
    private BitmapShader frostShader;
    private final Paint frostPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blurPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private Canvas sc, cc;
    private int vh = 640, activeTab = 0, bgSigRendered = -999;
    private boolean tr = false, released = false;

    // Progression / customization state
    private long score, highScore, coins;
    private int level = 1, xp, powerLevel, theme = 0, barn = 0, skin = 0;
    private boolean thockOn = true, mooOn = true, hapticsOn = true, effectsOn = true, picket, beds, lamps, sakura;
    private float thockVolume = 0.85f, mooCooldownSec = 6f;

    // Combo and feel
    private int streak = 0, mult = 1, lastMult = 1;
    private float comboLeft = 0f, clock = 0f, squashAge = 10f, happyLeft = 0f;
    private float levelBannerLeft = 0f, comboBannerLeft = 0f, blinkLeft = 0f, nextBlink = 2.8f;
    private int levelBannerValue = 0;
    private boolean blink = false, running = true, widgetDirty = false;
    private long lastTapMs = 0, lastFrameNanos = 0, lastMooMs = -20000, lastManualMooMs = -5000, lastWidgetPush = 0;

    // Opening sequence
    private float introTime = 0f;
    private boolean introDone = false;

    // Pill drag/scrub spring state
    private float thumbPos = TAB_CENTERS[0], thumbTarget = TAB_CENTERS[0], thumbVelocity = 0f;
    private boolean draggingPill = false, pillMoved = false;
    private int pillPointerId = -1;
    private float pillDownX = 0f, pillDownY = 0f;

    // Page scrolling and prop placement
    private float settingsScroll = 0f, touchStartY = 0f, scrollStart = 0f, touchDownVirtualY = 0f;
    private float gardenScroll = 0f, groundYCurrent = -1f;
    private int draggingProp = -1, pagePointerId = -1;
    private float propOffsetX = 0f, propOffsetY = 0f;
    private int insetBottomPx = 0, draggingSlider = 0;
    private boolean touchMoved = false;
    private long confirmResetUntil = 0L;

    // OTA sheet state
    private boolean otaOpen = false, installPermissionPending = false;
    private String otaState = "idle", otaMessage = "", readySha256 = "";
    private UpdateManager.ReleaseInfo otaInfo;
    private int otaProgress = 0;
    private static final int[] SET_H = {50, 50, 58, 50, 58, 50, 50, 52, 56, 50, 112};

    private String toastText = "";
    private long toastUntil = 0L;

    public FarmGameView(Context context) {
        super(context);
        prefs = context.getSharedPreferences(GameData.PREFS, Context.MODE_PRIVATE);
        SharedPreferences.Editor initEd = prefs.edit();
        FarmDecor.defaults(prefs, initEd);
        initEd.apply();
        sound = new SoundEngine(context);
        vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        screenPaint.setAntiAlias(false);
        screenPaint.setFilterBitmap(false);
        screenPaint.setDither(false);
        spritePaint.setAntiAlias(false);
        spritePaint.setFilterBitmap(false);
        spritePaint.setDither(false);
        p.setAntiAlias(false);
        rim.setStyle(Paint.Style.STROKE);
        initFrostNoise();
        setClickable(true);
        syncFromPrefs();
        lastMooMs = System.currentTimeMillis();
    }

    /** Generates a subtle deterministic ice-crystal grain tile for authentic frosted glass. */
    private void initFrostNoise() {
        int n = 64;
        frostNoiseBmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        Random nr = new Random(90210L);
        int[] pxls = new int[n * n];
        for (int i = 0; i < pxls.length; i++) {
            int r = nr.nextInt(10);
            if (r == 0) pxls[i] = 0x16FFFFFF;
            else if (r == 1) pxls[i] = 0x0EE0F8FF;
            else if (r == 2) pxls[i] = 0x0E051014;
            else pxls[i] = 0x04FFFFFF;
        }
        frostNoiseBmp.setPixels(pxls, 0, n, 0, 0, n, n);
        frostShader = new BitmapShader(frostNoiseBmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
        frostPaint.setShader(frostShader);
    }

    private float scaleFactor() { return Math.max(0.1f, getWidth() / (float) VW); }
    private float cooldownMs() { return mooCooldownSec * 1000f; }
    private long tapPower() { return GameRules.tapPower(powerLevel, level); }
    private float comboWindow() { return GameRules.comboWindow(level); }
    private String T(String en, String tur) { return tr ? tur : en; }

    void syncFromPrefs() {
        if (released) return;
        tr = GameData.langTr(prefs);
        score = Math.max(0L, prefs.getLong("score", 0L));
        highScore = Math.max(prefs.getLong("high_score", 0L), score);
        coins = Math.max(0L, prefs.getLong("coins", 0L));
        level = Math.max(1, prefs.getInt("level", 1));
        xp = Math.max(0, prefs.getInt("xp", 0));
        powerLevel = Math.max(0, prefs.getInt("power_level", 0));
        thockOn = prefs.getBoolean("thock_on", true);
        thockVolume = prefs.getFloat("thock_volume", 0.85f);
        mooOn = prefs.getBoolean("moo_on", true);
        mooCooldownSec = prefs.getFloat("moo_cooldown", 6f);
        hapticsOn = prefs.getBoolean("haptics", true);
        effectsOn = prefs.getBoolean("effects", true);

        int rawTheme = prefs.getInt("theme", 0);
        int rawBarn = prefs.getInt("barn_variant", 0);
        int rawSkin = prefs.getInt("cow_skin", 0);
        theme = (rawTheme >= 0 && rawTheme < GameData.THEME_COUNT && level >= GameData.minLevelForTheme(rawTheme)) ? rawTheme : 0;
        barn = (rawBarn >= 0 && rawBarn < 3 && level >= GameData.minLevelForBarn(rawBarn)) ? rawBarn : 0;
        skin = (rawSkin >= 0 && rawSkin < GameData.SKIN_COUNT && GameData.skinUnlocked(prefs, rawSkin)) ? rawSkin : 0;
        SharedPreferences.Editor fix = prefs.edit();
        boolean dirty = false;
        if (theme != rawTheme) { fix.putInt("theme", theme); dirty = true; }
        if (barn != rawBarn) { fix.putInt("barn_variant", barn); dirty = true; }
        if (skin != rawSkin) { fix.putInt("cow_skin", skin); dirty = true; }
        if (prefs.getLong("high_score", 0L) != highScore) { fix.putLong("high_score", highScore); dirty = true; }
        if (dirty) fix.apply();

        picket = prefs.getBoolean("decor_picket", false);
        beds = prefs.getBoolean("decor_beds", true);
        lamps = prefs.getBoolean("decor_lamps", false);
        sakura = prefs.getBoolean("decor_sakura", false) && level >= GameData.minLevelForBlossom();
        int sig = GameData.backgroundSignature(prefs);
        if (sig != bgSigRendered && bgBmp != null) rebuildDecorBitmaps();
        postInvalidate();
    }

    private void rebuildDecorBitmaps() {
        if (bgBmp == null || blurBgBmp == null) return;
        PixelArt.drawBaseBackground(new Canvas(bgBmp), p, VW, vh, theme, barn, picket);
        // Smooth 3-step optical down/upscale blur for creamy frosted Liquid Glass refraction
        int w1 = Math.max(24, VW / 4), h1 = Math.max(24, vh / 4);
        int w2 = Math.max(16, VW / 11), h2 = Math.max(16, vh / 11);
        int w3 = Math.max(24, VW / 6), h3 = Math.max(24, vh / 6);
        Bitmap b1 = Bitmap.createBitmap(w1, h1, Bitmap.Config.RGB_565);
        Bitmap b2 = Bitmap.createBitmap(w2, h2, Bitmap.Config.RGB_565);
        Bitmap b3 = Bitmap.createBitmap(w3, h3, Bitmap.Config.RGB_565);
        new Canvas(b1).drawBitmap(bgBmp, null, new Rect(0, 0, w1, h1), blurPaint);
        new Canvas(b2).drawBitmap(b1, null, new Rect(0, 0, w2, h2), blurPaint);
        new Canvas(b3).drawBitmap(b2, null, new Rect(0, 0, w3, h3), blurPaint);
        new Canvas(blurBgBmp).drawBitmap(b3, null, new Rect(0, 0, VW, vh), blurPaint);
        b1.recycle(); b2.recycle(); b3.recycle();
        bgSigRendered = GameData.backgroundSignature(prefs);
    }

    @Override public android.view.WindowInsets onApplyWindowInsets(WindowInsets insets) {
        insetBottomPx = readBottomInset(insets);
        postInvalidate();
        return super.onApplyWindowInsets(insets);
    }

    private static int readBottomInset(WindowInsets wi) {
        if (wi == null) return 0;
        return Build.VERSION.SDK_INT >= 30 ? wi.getInsets(WindowInsets.Type.navigationBars()).bottom : wi.getSystemWindowInsetBottom();
    }

    private float navBottomMargin() {
        float s = scaleFactor();
        int raw = insetBottomPx;
        if (Build.VERSION.SDK_INT >= 23 && getRootWindowInsets() != null) raw = Math.max(raw, readBottomInset(getRootWindowInsets()));
        return Math.max(20f, raw / s + 8f);
    }
    private float navPillY() { return vh - navBottomMargin() - 52f; }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        vh = Math.max(1, Math.round(h / (w / (float) VW)));
        screenBmp = Bitmap.createBitmap(VW, vh, Bitmap.Config.RGB_565);
        bgBmp = Bitmap.createBitmap(VW, vh, Bitmap.Config.RGB_565);
        blurBgBmp = Bitmap.createBitmap(VW, vh, Bitmap.Config.RGB_565);
        sc = new Canvas(screenBmp);
        cowBmp = Bitmap.createBitmap(128, 120, Bitmap.Config.ARGB_8888);
        cc = new Canvas(cowBmp);
        bgSigRendered = -999;
        rebuildDecorBitmaps();
    }

    // ---------------- Game loop ----------------
    private void update(float dt, long now) {
        clock += dt;
        if (!introDone) {
            introTime = Math.min(INTRO_DURATION, introTime + dt);
            if (introTime >= INTRO_DURATION) { introDone = true; thumbTarget = TAB_CENTERS[activeTab]; }
        }

        float targetGY = activeTab == 1 ? gardenSheetY() - 20f : vh * 0.56f;
        if (groundYCurrent < 0f) groundYCurrent = targetGY;
        groundYCurrent += (targetGY - groundYCurrent) * Math.min(1f, dt * 11f);

        // Underdamped spring drives the glass thumb both during scrub and on release.
        if (!draggingPill) thumbTarget = tabCenter(activeTab);
        float omega = 25f;
        float accel = (thumbTarget - thumbPos) * omega * omega - 2f * 0.80f * omega * thumbVelocity;
        thumbVelocity += accel * dt;
        thumbPos += thumbVelocity * dt;
        if (thumbPos < 58f || thumbPos > 306f) {
            thumbPos = Math.max(58f, Math.min(306f, thumbPos));
            thumbVelocity = 0f;
        }
        if (Math.abs(thumbTarget - thumbPos) < 0.06f && Math.abs(thumbVelocity) < 0.8f) {
            thumbPos = thumbTarget;
            thumbVelocity = 0f;
        }

        squashAge += dt;
        if (happyLeft > 0f) happyLeft = Math.max(0f, happyLeft - dt);
        if (levelBannerLeft > 0f) levelBannerLeft = Math.max(0f, levelBannerLeft - dt);
        if (comboBannerLeft > 0f) comboBannerLeft = Math.max(0f, comboBannerLeft - dt);
        nextBlink -= dt;
        if (nextBlink <= 0f) { blink = true; blinkLeft = 0.14f; nextBlink = 2.5f + rng.nextFloat() * 2.9f; }
        if (blink) { blinkLeft -= dt; if (blinkLeft <= 0f) blink = false; }
        if (comboLeft > 0f) {
            comboLeft -= dt;
            if (comboLeft <= 0f || now - lastTapMs > comboWindow() * 1000L) resetCombo();
        }
        if (activeTab == 0) {
            for (int i = 0; i < pc; i++) {
                plife[i] -= dt;
                if (plife[i] <= 0f) { remParticle(i); i--; continue; }
                if (ptype[i] == 0) pvy[i] += 160f * dt;
                else pvx[i] += (float) Math.sin(clock * 5f + i) * 8f * dt;
                px[i] += pvx[i] * dt;
                py[i] += pvy[i] * dt;
            }
            for (int i = 0; i < fc; i++) {
                flife[i] -= dt;
                if (flife[i] <= 0f) { remFloat(i); i--; continue; }
                fy[i] -= 46f * dt;
            }
        }
        if (widgetDirty && now - lastWidgetPush > 1100L) pushWidgets(now);
    }

    private void resetCombo() { comboLeft = 0f; streak = 0; mult = 1; }

    private void pushWidgets(long now) {
        widgetDirty = false;
        lastWidgetPush = now;
        prefs.edit().putLong("score", score).putLong("high_score", highScore).apply();
        BaseCowWidgetProvider.pushAll(getContext());
    }

    private final float[] px = new float[MAX_PARTICLES], py = new float[MAX_PARTICLES], pvx = new float[MAX_PARTICLES], pvy = new float[MAX_PARTICLES], plife = new float[MAX_PARTICLES];
    private final int[] ptype = new int[MAX_PARTICLES];
    private int pc = 0;
    private final float[] fx = new float[MAX_FLOATS], fy = new float[MAX_FLOATS], flife = new float[MAX_FLOATS];
    private final String[] ftext = new String[MAX_FLOATS];
    private final int[] fscale = new int[MAX_FLOATS];
    private int fc = 0;

    private void remParticle(int i) {
        int n = --pc;
        px[i] = px[n]; py[i] = py[n]; pvx[i] = pvx[n]; pvy[i] = pvy[n]; plife[i] = plife[n]; ptype[i] = ptype[n];
    }
    private void remFloat(int i) {
        int n = --fc;
        fx[i] = fx[n]; fy[i] = fy[n]; flife[i] = flife[n]; ftext[i] = ftext[n]; fscale[i] = fscale[n];
    }
    private void addParticle(float x, float y, int type) {
        if (pc >= MAX_PARTICLES) return;
        int i = pc++;
        px[i] = x; py[i] = y; ptype[i] = type;
        if (type == 0) { pvx[i] = -80 + rng.nextFloat() * 160; pvy[i] = -125 - rng.nextFloat() * 80; plife[i] = 0.5f + rng.nextFloat() * 0.25f; }
        else { pvx[i] = -20 + rng.nextFloat() * 40; pvy[i] = -45 - rng.nextFloat() * 40; plife[i] = 0.85f + rng.nextFloat() * 0.35f; }
    }
    private void addFloat(float x, float y, String text, int scale) {
        float minY = (levelBannerLeft > 0f || comboBannerLeft > 0f) ? 176f : 98f;
        for (int k = fc - 1; k >= 0; k--) {
            if (flife[k] > 0.58f && Math.abs(fx[k] - x) < 105f) {
                fx[k] = (fx[k] + x) * 0.5f;
                fy[k] = Math.max(minY, fy[k] - 7f);
                flife[k] = Math.min(0.95f, flife[k] + 0.2f);
                ftext[k] = text; fscale[k] = scale;
                return;
            }
        }
        if (fc >= MAX_FLOATS) remFloat(0);
        float half = PixelFont.width(text, scale) / 2f + 6f;
        int i = fc++;
        fx[i] = Math.max(half, Math.min(VW - half, x));
        fy[i] = Math.max(minY, y); flife[i] = 0.95f; ftext[i] = text; fscale[i] = scale;
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        long ns = System.nanoTime();
        float dt = lastFrameNanos == 0 ? 0.016f : Math.min(0.05f, (ns - lastFrameNanos) / 1e9f);
        lastFrameNanos = ns;
        if (running) update(dt, System.currentTimeMillis());

        renderPixelScene();
        float s = scaleFactor();
        canvas.save();
        canvas.scale(s, s);
        canvas.drawBitmap(screenBmp, 0, 0, screenPaint);
        canvas.restore();

        if (activeTab == 0) drawFarmHudOverlay(canvas);
        drawGlassTabLayer(canvas);
        drawFarmFloatingLayer(canvas);
        drawBanners(canvas);
        drawBottomNav(canvas);
        drawToast(canvas);
        if (!introDone) drawIntro(canvas);
        if (otaOpen) drawOtaSheet(canvas);
        if (running) postInvalidateOnAnimation();
    }

    private static float clamp01(float x) { return x < 0f ? 0f : (x > 1f ? 1f : x); }
    private static float easeOutCubic(float x) { float t = 1f - clamp01(x); return 1f - t * t * t; }
    private static float easeOutBack(float x) {
        float c1 = 1.70158f, c3 = c1 + 1f, t = clamp01(x) - 1f;
        return 1f + c3 * t * t * t + c1 * t * t;
    }

    private void renderPixelScene() {
        sc.drawColor(0xff58a743);
        if (!introDone) {
            float reveal = easeOutCubic(introTime / 1.15f);
            float over = 1f + 0.055f * (1f - reveal);
            float bw = VW * over, bh = vh * over;
            tmpDst.set((VW - bw) * 0.5f - 12f * (1f - reveal), (vh - bh) * 0.5f, (VW + bw) * 0.5f - 12f * (1f - reveal), (vh + bh) * 0.5f);
            sc.drawBitmap(bgBmp, null, tmpDst, screenPaint);
        } else {
            sc.drawBitmap(bgBmp, 0, 0, screenPaint);
        }

        drawBiomeAmbience();

        float groundY = groundYCurrent < 0f ? vh * 0.56f : groundYCurrent;
        sc.save();
        if (!introDone) sc.translate(-16f * (1f - easeOutCubic(introTime / 1.0f)), 0f);
        FarmDecor.drawAll(sc, p, prefs, VW, vh);
        sc.restore();

        PixelArt.drawCow(cc, p, clock, blink, happyLeft > 0f, happyLeft / 0.28f, skin);
        float k = squashAge < 0.65f ? (float) Math.exp(-squashAge * 10f) * (float) Math.cos(squashAge * 34f) : 0f;
        float breathe = (float) Math.sin(clock * 2.5f) * 0.008f;
        float dropOffset = 0f, introScale = 1f, introSquash = 0f, cowAlpha = 1f;

        if (!introDone) {
            cowAlpha = clamp01(introTime / 0.16f);
            if (introTime < 0.12f) {
                dropOffset = -280f;
                introScale = 0.86f;
            } else if (introTime < 0.38f) {
                float u = (introTime - 0.12f) / 0.26f;
                dropOffset = -280f * (1f - u * u);
                introScale = 0.88f + 0.12f * u;
            } else {
                float age = introTime - 0.38f;
                dropOffset = -Math.abs((float) Math.sin(age * 11f)) * 44f * (float) Math.exp(-age * 5.4f);
                introSquash = age < 0.45f ? (float) Math.exp(-age * 9f) * (float) Math.sin(age * 32f) * 0.14f : 0f;
            }
        }

        float cw = 198f * (1f + k * 0.19f - breathe) * introScale * (1f + introSquash);
        float ch = 186f * (1f - k * 0.16f + breathe) * introScale * (1f - introSquash);
        float left = (VW - cw) * 0.5f, bottom = groundY + 13f + dropOffset + (happyLeft > 0f ? -2f : 0f);
        int shadowAlpha = (int) (0x55 * clamp01(1f - Math.max(0f, -dropOffset) / 240f));
        p.setColor((shadowAlpha << 24) | 0x000f3f1e);
        float shadowW = Math.max(40f, 138f * (1f - Math.max(0f, -dropOffset) / 420f));
        sc.drawOval(180f - shadowW * 0.5f, groundY - 10, 180f + shadowW * 0.5f, groundY + 7, p);

        spritePaint.setAlpha((int) (255 * cowAlpha));
        dstCow.set(Math.round(left), Math.round(bottom - ch), Math.round(left + cw), Math.round(bottom));
        sc.drawBitmap(cowBmp, null, dstCow, spritePaint);
        spritePaint.setAlpha(255);

        for (int i = 0; i < pc; i++) {
            int x = Math.round(px[i]), y = Math.round(py[i]);
            if (ptype[i] == 0) {
                p.setColor(i % 3 == 0 ? 0xff2f7d32 : (i % 3 == 1 ? 0xff6bc04d : 0xff95d96b));
                sc.drawRect(x, y, x + 3, y + 5, p);
                p.setColor(0xff8ad65f); sc.drawRect(x + 1, y - 2, x + 2, y + 1, p);
            } else drawHeart(x - 4, y - 4, i % 2 == 0 ? 0xffff6f91 : 0xffff9eb5);
        }
        for (int i = 0; i < fc; i++) {
            int a = (int) (255 * Math.min(1f, flife[i] * 2.6f));
            int col = (a << 24) | (fscale[i] >= 3 ? 0x00ffd54b : 0x00ffffff);
            PixelFont.draw(sc, p, ftext[i], fx[i], fy[i], fscale[i], col, 0xff203820, true);
        }
    }

    private void drawBiomeAmbience() {
        if (theme == 0 || theme == 6) {
            drawButterfly(62 + (float) Math.sin(clock * 0.9f) * 22f, vh * 0.38f + (float) Math.cos(clock * 1.5f) * 13f);
            drawButterfly(296 + (float) Math.cos(clock * 0.7f) * 24f, vh * 0.33f + (float) Math.sin(clock * 1.4f) * 16f);
        } else if (theme == 1) {
            // Sunset seabirds & golden glints
            for (int i = 0; i < 3; i++) {
                float bx = ((clock * (18 + i * 5) + i * 130) % (VW + 40)) - 20;
                float by = 32 + i * 14 + (float) Math.sin(clock * 2.5f + i) * 3f;
                PixelArt.rect(sc, p, Math.round(bx), Math.round(by), 4, 2, 0xff4a2b3d);
                PixelArt.rect(sc, p, Math.round(bx) - 3, Math.round(by) - 1, 3, 2, 0xff4a2b3d);
                PixelArt.rect(sc, p, Math.round(bx) + 4, Math.round(by) - 1, 3, 2, 0xff4a2b3d);
            }
            for (int i = 0; i < 12; i++) {
                float sx = (i * 33 + 12) % VW, sy = 100 + (i * 37) % (Math.max(40, vh - 200));
                if (Math.sin(clock * 3.1f + i * 1.7f) > 0.35f) PixelArt.rect(sc, p, Math.round(sx), Math.round(sy), 3, 3, 0xffffe599);
            }
        } else if (theme == 2 || theme == 7) {
            // Fireflies / glowing forest motes
            int col = theme == 7 ? 0xff7ef7d4 : 0xffffe88a;
            for (int i = 0; i < 14; i++) {
                float fx = ((i * 39 + (float) Math.sin(clock * 0.7f + i * 1.3f) * 26f) % VW + VW) % VW;
                float fy = 120 + (i * 29) % Math.max(80, vh - 220) + (float) Math.cos(clock * 1.1f + i) * 14f;
                float a = 0.35f + 0.65f * Math.max(0f, (float) Math.sin(clock * 2.8f + i * 2.1f));
                p.setColor(withAlpha(col, a));
                sc.drawRect(fx - 2, fy - 2, fx + 2, fy + 2, p);
            }
        } else if (theme == 3) {
            // Drifting sakura petals
            for (int i = 0; i < 18; i++) {
                float pxp = ((i * 23 - clock * (18 + (i % 4) * 6)) % VW + VW) % VW;
                float pyp = ((i * 41 + clock * (24 + (i % 3) * 8)) % vh);
                PixelArt.rect(sc, p, Math.round(pxp), Math.round(pyp), 3, 2, i % 2 == 0 ? 0xffffc2d6 : 0xffffe6ef);
            }
        } else if (theme == 4) {
            // Falling autumn leaves
            int[] cols = {0xffd94e2a, 0xfff08b2d, 0xfff7c845};
            for (int i = 0; i < 16; i++) {
                float lx = ((i * 29 + (float) Math.sin(clock * 1.4f + i) * 20f) % VW + VW) % VW;
                float ly = ((i * 39 + clock * (26 + (i % 4) * 7)) % vh);
                PixelArt.rect(sc, p, Math.round(lx), Math.round(ly), 4, 3, cols[i % 3]);
            }
        } else if (theme == 5) {
            // Soft drifting snowflakes
            for (int i = 0; i < 28; i++) {
                float sx = ((i * 19 + (float) Math.sin(clock * 0.9f + i * 0.7f) * 14f) % VW + VW) % VW;
                float sy = ((i * 29 + clock * (22 + (i % 3) * 9)) % vh);
                int sz = (i % 3 == 0) ? 3 : 2;
                PixelArt.rect(sc, p, Math.round(sx), Math.round(sy), sz, sz, 0xf2ffffff);
            }
        }
    }

    private void drawButterfly(float bx, float by) {
        int x = Math.round(bx), y = Math.round(by), w = ((int) (clock * 12) % 2 == 0) ? 4 : 2;
        PixelArt.rect(sc, p, x - w - 1, y - 2, w, 4, 0xffffd64d);
        PixelArt.rect(sc, p, x + 2, y - 2, w, 4, 0xffffd64d);
        PixelArt.rect(sc, p, x, y - 1, 2, 4, 0xff4a3422);
    }
    private void drawHeart(int x, int y, int c) {
        PixelArt.rect(sc, p, x + 1, y, 2, 1, c); PixelArt.rect(sc, p, x + 5, y, 2, 1, c);
        PixelArt.rect(sc, p, x, y + 1, 8, 3, c); PixelArt.rect(sc, p, x + 1, y + 4, 6, 1, c);
        PixelArt.rect(sc, p, x + 2, y + 5, 4, 1, c); PixelArt.rect(sc, p, x + 3, y + 6, 2, 1, c);
        PixelArt.rect(sc, p, x + 1, y + 1, 2, 1, 0xffffd7e1);
    }

    // ---------------- Native-resolution Frosted (Buzlu) Liquid Glass ----------------
    private void glassSurface(Canvas c, float x, float y, float w, float h, float radius) {
        ui.setShader(null);
        // Soft ambient drop shadow
        rf.set(x + 1f, y + 4.5f, x + w + 1f, y + h + 4.5f);
        ui.setColor(0x52030A0E);
        c.drawRoundRect(rf, radius, radius, ui);

        rf.set(x, y, x + w, y + h);
        clipPath.reset();
        clipPath.addRoundRect(rf, radius, radius, Path.Direction.CW);
        c.save();
        c.clipPath(clipPath);

        // 1. Live blurred backdrop refraction behind the glass card
        if (blurBgBmp != null) {
            tmpSrc.set(Math.max(0, Math.round(x)), Math.max(0, Math.round(y)),
                    Math.min(VW, Math.round(x + w)), Math.min(vh, Math.round(y + h)));
            tmpDst.set(x, y, x + w, y + h);
            if (tmpSrc.width() > 0 && tmpSrc.height() > 0) {
                c.drawBitmap(blurBgBmp, tmpSrc, tmpDst, blurPaint);
            }
        }

        // 2. Contrast tint veil so white/gold text stays crisp on bright Frost/Coast & dark Night maps
        ui.setShader(new LinearGradient(x, y, x, y + h,
                new int[]{0x7A17272E, 0x8C101E24, 0x9C0B1519},
                new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(rf, ui);

        // 3. Icy milky frosted glaze (gives unmistakable "buzlu cam" look)
        ui.setShader(new LinearGradient(x, y, x + w * 0.65f, y + h,
                new int[]{0x4CEAF8FF, 0x24C6E6F2, 0x0AFFFFFF},
                new float[]{0f, 0.42f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(rf, ui);
        ui.setShader(null);

        // 4. Procedural frosted crystal micro-grain texture
        if (frostShader != null) {
            c.drawRect(rf, frostPaint);
        }

        c.restore();

        // 5. Crisp frosted outer rim + top specular edge + subtle icy bottom bounce
        rim.setStrokeWidth(1.25f);
        rim.setColor(0xC2ECFBFF);
        c.drawRoundRect(rf, radius, radius, rim);

        ui.setStrokeCap(Paint.Cap.ROUND);
        ui.setStrokeWidth(1.85f);
        ui.setColor(0xCCFFFFFF);
        c.drawLine(x + radius * 0.65f, y + 1.8f, x + w - radius * 0.65f, y + 1.8f, ui);
        ui.setStrokeWidth(1.05f);
        ui.setColor(0x4AB8ECFF);
        c.drawLine(x + radius * 0.72f, y + h - 1.8f, x + w - radius * 0.72f, y + h - 1.8f, ui);
        ui.setStrokeWidth(0f);
    }

    private void label(Canvas c, String s, float x, float y, float size, int color, boolean bold, Paint.Align align) {
        ui.setShader(null);
        ui.setTypeface(bold ? fBold : fReg);
        ui.setTextSize(size);
        ui.setColor(color);
        ui.setTextAlign(align);
        ui.setStrokeWidth(0f);
        c.drawText(s, x, y, ui);
    }

    private String ellipsize(String text, float maxWidth, float size, boolean bold) {
        String s = text == null ? "" : text;
        ui.setTypeface(bold ? fBold : fReg);
        ui.setTextSize(size);
        if (ui.measureText(s) <= maxWidth) return s;
        String ell = "…";
        int lo = 0, hi = s.length();
        while (lo < hi) {
            int mid = (lo + hi + 1) / 2;
            if (ui.measureText(s.substring(0, mid) + ell) <= maxWidth) lo = mid;
            else hi = mid - 1;
        }
        return s.substring(0, lo) + ell;
    }

    private void labelFit(Canvas c, String s, float x, float y, float maxWidth, float size, int color, boolean bold, Paint.Align align) {
        float fitSize = size;
        ui.setTypeface(bold ? fBold : fReg);
        while (fitSize > 7f) {
            ui.setTextSize(fitSize);
            if (ui.measureText(s) <= maxWidth) break;
            fitSize -= 0.4f;
        }
        String value = ellipsize(s, maxWidth, fitSize, bold);
        label(c, value, x, y, fitSize, color, bold, align);
    }

    private void pill(Canvas c, float x, float y, float w, float h, String s, int bg, int fg, float size) {
        rf.set(x, y, x + w, y + h);
        ui.setShader(null);
        ui.setColor(bg);
        c.drawRoundRect(rf, h / 2f, h / 2f, ui);
        rim.setColor(0x40FFFFFF);
        rim.setStrokeWidth(0.9f);
        c.drawRoundRect(rf, h / 2f, h / 2f, rim);
        ui.setTypeface(fBold);
        ui.setTextSize(size);
        Paint.FontMetrics fm = ui.getFontMetrics();
        labelFit(c, s, x + w / 2f, y + h / 2f - (fm.ascent + fm.descent) / 2f, w - 12f, size, fg, true, Paint.Align.CENTER);
    }

    private void drawFarmHudOverlay(Canvas canvas) {
        float s = scaleFactor();
        canvas.save();
        canvas.scale(s, s);
        glassSurface(canvas, 8, 8, 112, 38, 12);
        label(canvas, tr ? "SKOR" : "SCORE", 17, 21, 8.5f, 0xffa8e8c6, true, Paint.Align.LEFT);
        labelFit(canvas, fmt(score), 17, 38, 94, 16, 0xffffffff, true, Paint.Align.LEFT);

        glassSurface(canvas, 126, 8, 112, 38, 12);
        label(canvas, tr ? "REKOR" : "BEST", 135, 21, 8.5f, 0xffa8e8c6, true, Paint.Align.LEFT);
        labelFit(canvas, fmt(highScore), 135, 38, 94, 16, 0xffffd86b, true, Paint.Align.LEFT);

        glassSurface(canvas, 244, 8, 50, 38, 12);
        iconPaint.setColor(0xfff1fff6);
        iconPaint.setStyle(Paint.Style.FILL);
        iconPaint.setStrokeWidth(2f);
        canvas.drawRect(255, 21, 260, 33, iconPaint);
        Path horn = new Path();
        horn.moveTo(260, 21); horn.lineTo(267, 16); horn.lineTo(267, 38); horn.lineTo(260, 33); horn.close();
        canvas.drawPath(horn, iconPaint);
        if (thockOn) {
            iconPaint.setStyle(Paint.Style.STROKE);
            iconPaint.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawArc(265, 21, 280, 35, -45, 90, false, iconPaint);
            canvas.drawArc(268, 18, 285, 38, -45, 90, false, iconPaint);
        } else {
            iconPaint.setStrokeWidth(2.2f);
            canvas.drawLine(272, 21, 285, 34, iconPaint);
            canvas.drawLine(285, 21, 272, 34, iconPaint);
        }

        glassSurface(canvas, 300, 8, 52, 38, 12);
        label(canvas, tr ? "TR" : "EN", 326, 33, 15, 0xffffffff, true, Paint.Align.CENTER);

        glassSurface(canvas, 8, 52, 176, 36, 12);
        labelFit(canvas, (tr ? "KOMBO X" : "COMBO X") + mult, 18, 67, 104, 11, mult > 1 ? 0xffffd86b : 0xffe6f8ef, true, Paint.Align.LEFT);
        int pips = GameRules.comboStepProgress(streak, mult);
        for (int i = 0; i < 3; i++) {
            rf.set(137 + i * 13, 59, 146 + i * 13, 65);
            ui.setColor(i < pips || mult >= 16 ? 0xffffd86b : 0x35FFFFFF);
            canvas.drawRoundRect(rf, 3, 3, ui);
        }
        rf.set(18, 77, 174, 81);
        ui.setColor(0x38FFFFFF);
        canvas.drawRoundRect(rf, 2, 2, ui);
        float comboFrac = comboLeft > 0f ? Math.min(1f, comboLeft / comboWindow()) : 0f;
        if (comboFrac > 0f) {
            rf.set(18, 77, 18 + 156 * comboFrac, 81);
            ui.setColor(mult >= 8 ? 0xffff7b5c : 0xff7ee6a8);
            canvas.drawRoundRect(rf, 2, 2, ui);
        }

        glassSurface(canvas, 190, 52, 162, 36, 12);
        label(canvas, "LV " + level, 200, 67, 11, 0xffa8f2c5, true, Paint.Align.LEFT);
        int need = GameData.xpNeeded(level);
        labelFit(canvas, xp + "/" + need, 342, 67, 96, 10, 0xffd8eee4, false, Paint.Align.RIGHT);
        rf.set(200, 77, 342, 81);
        ui.setColor(0x38FFFFFF);
        canvas.drawRoundRect(rf, 2, 2, ui);
        rf.set(200, 77, 200 + 142f * Math.min(1f, xp / (float) need), 81);
        ui.setColor(0xff68dfa0);
        canvas.drawRoundRect(rf, 2, 2, ui);
        canvas.restore();
    }

    private static String fmt(long n) {
        if (n >= 1000000L) return (n / 100000L) / 10f + "M";
        if (n >= 100000L) return (n / 1000L) + "K";
        return String.valueOf(n);
    }

    // ---------------- Opening sequence ----------------
    private void drawIntro(Canvas canvas) {
        float s = scaleFactor();
        canvas.save();
        canvas.scale(s, s);

        float reveal = easeOutCubic(introTime / 1.2f);
        float veilAlpha = 1f - clamp01((introTime - 0.05f) / 1.25f);
        // Deep meadow veil and two parallax hill layers clear at different speeds.
        ui.setShader(new LinearGradient(0, 0, 0, vh,
                withAlpha(0xff102d24, veilAlpha), withAlpha(0xff2d6840, veilAlpha), Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, VW, vh, ui);
        ui.setShader(null);
        if (veilAlpha > 0.01f) {
            float hillA = clamp01(1f - introTime / 1.45f);
            ui.setColor(withAlpha(0xff1d5138, hillA * 0.9f));
            canvas.drawOval(-110 + introTime * 42f, vh * 0.54f, 290 + introTime * 42f, vh + 80, ui);
            ui.setColor(withAlpha(0xff3e8750, hillA * 0.85f));
            canvas.drawOval(60 - introTime * 54f, vh * 0.59f, 480 - introTime * 54f, vh + 90, ui);
        }

        // Diagonal light sweep across the whole reveal.
        if (introTime > 0.55f && introTime < 1.85f) {
            float lp = (introTime - 0.55f) / 1.3f;
            float lx = -180f + lp * 720f;
            Path beam = new Path();
            beam.moveTo(lx, 0); beam.lineTo(lx + 76, 0); beam.lineTo(lx - 110, vh); beam.lineTo(lx - 186, vh); beam.close();
            ui.setShader(new LinearGradient(lx - 180, 0, lx + 80, 0, new int[]{0x00FFFFFF, 0x38FFF7DC, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
            canvas.drawPath(beam, ui);
            ui.setShader(null);
        }

        // Springy title emblem card.
        float titleT = clamp01(introTime / 0.78f);
        float ts = 0.74f + 0.26f * easeOutBack(titleT);
        float titleAlpha = clamp01(introTime / 0.25f) * (1f - clamp01((introTime - 1.95f) / 0.35f));
        float titleY = Math.max(76f, vh * 0.56f - 286f);
        int layer = canvas.saveLayerAlpha(0, titleY - 60, VW, titleY + 110, (int) (255 * titleAlpha));
        canvas.save();
        canvas.translate(VW / 2f, titleY + 38f);
        canvas.scale(ts, ts);
        glassSurface(canvas, -136, -40, 272, 80, 22);
        // Small brass bell medallion above emblem.
        rf.set(-13, -34, 13, -8); ui.setColor(0xfff2c14e); canvas.drawRoundRect(rf, 12, 12, ui);
        rim.setColor(0xffffffff); rim.setStrokeWidth(1.4f); canvas.drawRoundRect(rf, 12, 12, rim);
        label(canvas, "MOO MEADOW", 0, 14, 25, 0xffffffff, true, Paint.Align.CENTER);
        label(canvas, T("A COZY PIXEL PASTURE", "MUTLU PİKSEL ÇAYIRI"), 0, 30, 10.5f, 0xffb8f0cf, true, Paint.Align.CENTER);
        // Specular sweep contained inside the emblem card.
        if (introTime > 0.35f && introTime < 1.45f) {
            float sx = -190f + ((introTime - 0.35f) / 1.1f) * 380f;
            rf.set(sx, -40, sx + 38, 40);
            ui.setShader(new LinearGradient(sx, 0, sx + 38, 0, 0x00FFFFFF, 0x48FFFFFF, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(rf, 8, 8, ui);
            ui.setShader(null);
        }
        canvas.restore();
        canvas.restoreToCount(layer);

        // Bell glint timed to the cow's landing, anchored to the bell in the sprite.
        if (introTime > 0.48f && introTime < 1.45f) {
            float glint = Math.max(0f, 1f - Math.abs(introTime - 0.88f) / 0.42f);
            float gy = vh * 0.56f + 13f - 186f * 0.33f;
            float gx = VW * 0.5f;
            ui.setColor(withAlpha(0xffffe58a, glint * 0.22f));
            canvas.drawCircle(gx, gy, 16f + 10f * glint, ui);
            drawStar(canvas, gx, gy, 5f + 14f * glint, withAlpha(0xffffffff, glint));
            drawStar(canvas, gx + 30f, gy - 22f, 3f + 7f * glint, withAlpha(0xfffff0a6, glint * 0.9f));
        }

        // Crisp creator credit underneath the cow.
        float creditA = clamp01((introTime - 0.62f) / 0.38f) * (1f - clamp01((introTime - 1.95f) / 0.35f));
        float creditY = vh * 0.56f + 36f + (1f - easeOutCubic((introTime - 0.62f) / 0.45f)) * 14f;
        int creditLayer = canvas.saveLayerAlpha(36, creditY - 8, VW - 36, creditY + 46, (int) (255 * creditA));
        glassSurface(canvas, 52, creditY, VW - 104, 34, 17);
        label(canvas, CREDIT, VW / 2f, creditY + 22, 12.5f, 0xfffff4dc, true, Paint.Align.CENTER);
        canvas.restoreToCount(creditLayer);

        float hintA = clamp01((introTime - 0.95f) / 0.35f) * (1f - clamp01((introTime - 1.85f) / 0.35f));
        label(canvas, T("Tap anywhere to skip", "Geçmek için ekrana dokun"), VW / 2f, Math.min(navPillY() - 14f, creditY + 56f), 10.5f, withAlpha(0xffe5fff0, hintA), false, Paint.Align.CENTER);
        canvas.restore();
    }

    private static int withAlpha(int color, float factor) {
        return (color & 0x00ffffff) | (((int) (Color.alpha(color) * clamp01(factor))) << 24);
    }

    private void drawStar(Canvas c, float x, float y, float r, int color) {
        if (r < 0.5f) return;
        Path star = new Path();
        star.moveTo(x, y - r); star.lineTo(x + r * 0.18f, y - r * 0.18f);
        star.lineTo(x + r, y); star.lineTo(x + r * 0.18f, y + r * 0.18f);
        star.lineTo(x, y + r); star.lineTo(x - r * 0.18f, y + r * 0.18f);
        star.lineTo(x - r, y); star.lineTo(x - r * 0.18f, y - r * 0.18f);
        star.close();
        ui.setShader(null); ui.setColor(color); c.drawPath(star, ui);
    }

    private void skipIntro() {
        if (introDone) return;
        introDone = true;
        introTime = INTRO_DURATION;
        thumbTarget = tabCenter(activeTab);
        postInvalidate();
    }

    // ---------------- Floating capsule navigation ----------------
    private static float tabCenter(int index) { return TAB_CENTERS[Math.max(0, Math.min(3, index))]; }
    private static int nearestTab(float x) { return Math.max(0, Math.min(3, Math.round((x - 68f) / 76f))); }

    private void drawGlassTabLayer(Canvas canvas) {
        if (activeTab == 0) return;
        float s = scaleFactor();
        canvas.save();
        canvas.scale(s, s);
        if (activeTab == 1) drawGardenPage(canvas);
        else {
            canvas.drawBitmap(blurBgBmp, null, new Rect(0, 0, VW, vh), blurPaint);
            ui.setShader(new LinearGradient(0, 0, 0, vh, 0x9C12232B, 0xC40B161C, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, VW, vh, ui);
            ui.setShader(null);
            if (frostShader != null) canvas.drawRect(0, 0, VW, vh, frostPaint);
            if (activeTab == 2) drawLevelsPage(canvas); else drawSettingsPage(canvas);
        }
        canvas.restore();
    }

    private void drawFarmFloatingLayer(Canvas canvas) {
        if (activeTab != 0 || (!introDone && introTime < 1.55f)) return;
        float s = scaleFactor();
        canvas.save();
        canvas.scale(s, s);
        float y = navPillY() - 54f, x = 250, w = 102, h = 44;
        long now = System.currentTimeMillis();
        boolean ready = now - lastManualMooMs >= 1800L;
        glassSurface(canvas, x, y, w, h, 16);
        if (!ready) {
            float prog = Math.min(1f, (now - lastManualMooMs) / 1800f);
            rf.set(x + 10, y + h - 6, x + w - 10, y + h - 3); ui.setColor(0x33FFFFFF); canvas.drawRoundRect(rf, 2, 2, ui);
            rf.set(x + 10, y + h - 6, x + 10 + (w - 20) * prog, y + h - 3); ui.setColor(0xffff9fbb); canvas.drawRoundRect(rf, 2, 2, ui);
        }
        label(canvas, ready ? "Mö!  ♪" : "Mö…", x + w / 2f, y + 20, 13.5f, ready ? 0xffffd5e3 : 0xffd5c7cc, true, Paint.Align.CENTER);
        label(canvas, T("MOO", "BÖĞÜR"), x + w / 2f, y + 34, 8.5f, 0xffe8b9ca, false, Paint.Align.CENTER);

        float sx = 8, sw = 80;
        glassSurface(canvas, sx, y, sw, h, 16);
        rf.set(sx + 9, y + 11, sx + 31, y + 33); ui.setColor(skinPreviewColor(skin)); canvas.drawRoundRect(rf, 11, 11, ui);
        rim.setColor(0xffffffff); rim.setStrokeWidth(1.3f); canvas.drawRoundRect(rf, 11, 11, rim);
        label(canvas, T("SKIN", "RENK"), sx + 55, y + 26, 9, 0xffffffff, true, Paint.Align.CENTER);

        // Quick frosted MAP switcher pill next to SKIN
        float mx = 94, mw = 104;
        glassSurface(canvas, mx, y, mw, h, 16);
        rf.set(mx + 9, y + 11, mx + 31, y + 33); ui.setColor(themePreviewColor(theme)); canvas.drawRoundRect(rf, 11, 11, ui);
        rim.setColor(0xe6ffffff); rim.setStrokeWidth(1.3f); canvas.drawRoundRect(rf, 11, 11, rim);
        labelFit(canvas, T("MAP", "HARİTA"), mx + 64, y + 20, 62, 8.8f, 0xffd7f4ff, true, Paint.Align.CENTER);
        labelFit(canvas, GameData.themeName(theme, tr), mx + 64, y + 33, 62, 8.0f, 0xffffffff, false, Paint.Align.CENTER);
        canvas.restore();
    }

    private void drawBanners(Canvas canvas) {
        if ((!introDone && introTime < 1.6f) || activeTab != 0) return;
        float s = scaleFactor();
        canvas.save(); canvas.scale(s, s);
        // Fixed zone below the HUD (ends at y=88) and above the cow's forehead.
        float topY = 98f;
        if (levelBannerLeft > 0f && levelBannerValue > 0) {
            glassSurface(canvas, 76, topY, 208, 28, 14);
            label(canvas, tr ? "SEVİYE " + levelBannerValue + "!" : "LEVEL " + levelBannerValue + "!", VW / 2f, topY + 19, 12.5f, 0xffffd86b, true, Paint.Align.CENTER);
        }
        if (comboBannerLeft > 0f && effectsOn && mult > 1) {
            float y = topY + (levelBannerLeft > 0f && levelBannerValue > 0 ? 33f : 0f);
            glassSurface(canvas, 98, y, 164, 26, 13);
            label(canvas, "COMBO X" + mult + "!", VW / 2f, y + 18, 12, 0xffffd86b, true, Paint.Align.CENTER);
        }
        canvas.restore();
    }

    private void drawBottomNav(Canvas canvas) {
        if (!introDone && introTime < 1.45f) return;
        float s = scaleFactor();
        float introAlpha = introDone ? 1f : clamp01((introTime - 1.45f) / 0.65f);
        float py = navPillY();
        canvas.save();
        canvas.scale(s, s);
        int layer = canvas.saveLayerAlpha(20, py - 16, VW - 20, py + 70, (int) (255 * introAlpha));

        rf.set(32, py + 6, 328, py + 58); ui.setShader(null); ui.setColor(0x70050E0B); canvas.drawRoundRect(rf, 28, 28, ui);
        rf.set(32, py, 328, py + 52);
        clipPath.reset(); clipPath.addRoundRect(rf, 26, 26, Path.Direction.CW);
        canvas.save(); canvas.clipPath(clipPath);
        tmpSrc.set(32, Math.round(py), 328, Math.round(py + 52));
        tmpDst.set(32, py, 328, py + 52);
        canvas.drawBitmap(blurBgBmp, tmpSrc, tmpDst, blurPaint);
        ui.setShader(new LinearGradient(32, py, 328, py + 52, 0x80213A45, 0x9E0E1D24, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rf, 26, 26, ui);
        ui.setShader(new LinearGradient(32, py, 328, py + 52, 0x42E8F8FF, 0x0CCCEEFF, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rf, 26, 26, ui);
        ui.setShader(null);
        if (frostShader != null) canvas.drawRect(rf, frostPaint);
        canvas.restore();

        rim.setColor(0xCCEAFBFF); rim.setStrokeWidth(1.35f); canvas.drawRoundRect(rf, 26, 26, rim);
        ui.setStrokeCap(Paint.Cap.ROUND); ui.setStrokeWidth(1.7f); ui.setColor(0xCCFFFFFF);
        canvas.drawLine(64, py + 2f, 296, py + 2f, ui); ui.setStrokeWidth(0f);

        float cy = py + 26f;
        // Frosted crystal sliding glass thumb
        rf.set(thumbPos - 29, py + 5, thumbPos + 29, py + 47);
        ui.setColor(draggingPill ? 0x40AEEBFF : 0x26AEEBFF); canvas.drawRoundRect(rf, 21, 21, ui);
        rf.set(thumbPos - 25, py + 6, thumbPos + 25, py + 46);
        ui.setShader(new LinearGradient(thumbPos, py + 6, thumbPos, py + 46, 0xE6E9FBFF, 0xCC9ADFF2, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rf, 20, 20, ui);
        ui.setShader(null);
        rim.setColor(0xF5FFFFFF); rim.setStrokeWidth(draggingPill ? 1.8f : 1.35f); canvas.drawRoundRect(rf, 20, 20, rim);
        ui.setColor(0xD9FFFFFF); canvas.drawRoundRect(new RectF(thumbPos - 17, py + 9, thumbPos + 17, py + 11), 1, 1, ui);

        for (int i = 0; i < 4; i++) drawNavIcon(canvas, i, TAB_CENTERS[i], cy, Math.abs(TAB_CENTERS[i] - thumbPos) < 25f);
        canvas.restoreToCount(layer);
        canvas.restore();
    }

    private void drawNavIcon(Canvas c, int idx, float cx, float cy, boolean active) {
        int col = active ? 0xff153826 : 0xf2eef7f3;
        iconPaint.setStyle(Paint.Style.FILL); iconPaint.setColor(col); iconPaint.setStrokeWidth(2.2f); iconPaint.setStrokeCap(Paint.Cap.ROUND);
        if (idx == 0) {
            Path r = new Path(); r.moveTo(cx - 11, cy - 1); r.lineTo(cx, cy - 11); r.lineTo(cx + 11, cy - 1); r.close(); c.drawPath(r, iconPaint);
            c.drawRect(cx - 9, cy - 2, cx + 9, cy + 10, iconPaint);
            iconPaint.setColor(active ? 0xffb8f8d4 : 0xff27353d); c.drawRect(cx - 3, cy + 3, cx + 3, cy + 10, iconPaint);
        } else if (idx == 1) {
            iconPaint.setStyle(Paint.Style.STROKE); iconPaint.setColor(col);
            c.drawLine(cx, cy + 1, cx, cy + 12, iconPaint); c.drawLine(cx, cy + 8, cx - 4, cy + 6, iconPaint);
            iconPaint.setStyle(Paint.Style.FILL);
            for (int k = 0; k < 5; k++) { double ang = k * Math.PI * 2 / 5 - Math.PI / 2; c.drawCircle(cx + (float) Math.cos(ang) * 5.5f, cy - 4 + (float) Math.sin(ang) * 5.5f, 4f, iconPaint); }
            iconPaint.setColor(active ? 0xffd9931e : 0xffffd36b); c.drawCircle(cx, cy - 4, 3.2f, iconPaint);
        } else if (idx == 2) {
            c.drawRoundRect(new RectF(cx - 10, cy + 3, cx - 5, cy + 11), 2, 2, iconPaint);
            c.drawRoundRect(new RectF(cx - 2.5f, cy - 2, cx + 2.5f, cy + 11), 2, 2, iconPaint);
            c.drawRoundRect(new RectF(cx + 5, cy - 10, cx + 10, cy + 11), 2, 2, iconPaint);
        } else {
            iconPaint.setStyle(Paint.Style.STROKE); iconPaint.setColor(col); iconPaint.setStrokeWidth(2.4f);
            c.drawCircle(cx, cy, 7f, iconPaint); iconPaint.setStrokeWidth(2.8f);
            for (int k = 0; k < 8; k++) { double a = k * Math.PI / 4; c.drawLine(cx + (float) Math.cos(a) * 7, cy + (float) Math.sin(a) * 7, cx + (float) Math.cos(a) * 10, cy + (float) Math.sin(a) * 10, iconPaint); }
            c.drawCircle(cx, cy, 2.5f, iconPaint);
        }
    }

    // ---------------- Garden, Levels, Settings pages ----------------
    private void drawGlassHeader(Canvas c, String title, String subtitle) {
        label(c, title, 20, 43, 20, 0xffffffff, true, Paint.Align.LEFT);
        labelFit(c, subtitle, 20, 62, 320, 10.5f, 0xffbce8d1, false, Paint.Align.LEFT);
    }

    private float contentBottomY() { return navPillY() - 58f; }
    private float gardenSheetY() { return Math.max(178f, Math.min(276f, navPillY() - 284f)); }
    private float gardenItemY(int i) { return gardenSheetY() + 88f + i * 37f; }
    private float gardenListTop() { return gardenSheetY() + 88f; }
    private float gardenListBottom() { return contentBottomY(); }
    private float gardenMaxScroll() { return Math.max(0f, gardenItemY(6) + 34f + 5f - gardenListBottom()); }

    private void drawGardenPage(Canvas c) {
        pill(c, 64, 12, 232, 26, T("DRAG PROPS IN LIVE PREVIEW", "ÖNİZLEMEDE DEKOR SÜRÜKLE"), 0xE0182D25, 0xffd8ffe9, 9.5f);
        float sy = gardenSheetY(), sb = navPillY() - 48f;
        rf.set(10, sy, 350, sb);
        clipPath.reset(); clipPath.addRoundRect(rf, 24, 24, Path.Direction.CW);
        c.save(); c.clipPath(clipPath);
        c.drawBitmap(blurBgBmp, 0, 0, screenPaint);
        c.restore();

        glassSurface(c, 10, sy, 340, sb - sy, 24);
        rf.set(150, sy + 8, 210, sy + 11); ui.setColor(0x55FFFFFF); c.drawRoundRect(rf, 2, 2, ui);
        labelFit(c, T("Cow & Farm Studio", "Sığır & Çiftlik Stüdyosu"), 24, sy + 29, 205, 13.5f, 0xffffffff, true, Paint.Align.LEFT);
        labelFit(c, skinName(skin), 336, sy + 29, 112, 10, 0xff9ff0c0, true, Paint.Align.RIGHT);

        for (int i = 0; i < GameData.SKIN_COUNT; i++) {
            float cx = 34 + i * 48f, cy = sy + 56f;
            boolean unlocked = GameData.skinUnlocked(prefs, i);
            rf.set(cx - 14, cy - 14, cx + 14, cy + 14); ui.setColor(skinPreviewColor(i)); c.drawRoundRect(rf, 14, 14, ui);
            rim.setColor(skin == i ? 0xff8ff0b2 : 0x99FFFFFF); rim.setStrokeWidth(skin == i ? 2.6f : 1.2f); c.drawRoundRect(rf, 14, 14, rim);
            rf.set(cx - 7, cy - 7, cx - 1, cy - 1); ui.setColor(new int[]{0xff202326,0xffb87b42,0xff5b341f,0xffd28e20,0xffe66f98,0xff24252b,0xff171b2e}[i]); c.drawRoundRect(rf, 3, 3, ui);
            if (!unlocked) {
                rf.set(cx - 14, cy - 14, cx + 14, cy + 14); ui.setColor(0xB5091410); c.drawRoundRect(rf, 14, 14, ui);
                label(c, "L" + GameData.skinLevels()[i], cx, cy + 3, 8.5f, 0xffffffff, true, Paint.Align.CENTER);
            }
        }
        labelFit(c, GameData.skinUnlockLabel(skin, tr), 180, sy + 83, 250, 8.5f, 0xffc2e4d5, false, Paint.Align.CENTER);

        float lt = gardenListTop(), lb = gardenListBottom();
        c.save(); c.clipRect(12, lt, 348, lb); c.translate(0, -gardenScroll);
        String[] names = {T("Fence style", "Çit tipi"), T("Flower beds", "Çiçek tarhları"), T("Lamps", "Fenerler"), T("Blossom trees", "Çiçekli ağaçlar"), T("Barn variant", "Ahır modeli"), T("Map / Biome", "Harita / Tema"), T("Arrange preset", "Yerleşim düzeni")};
        String[] barnNames = {T("Red", "Kırmızı"), T("Teal", "Turkuaz"), T("Blue", "Mavi")};
        for (int i = 0; i < 7; i++) {
            float y = gardenItemY(i);
            glassSurface(c, 20, y, 320, 34, 11);
            String val; boolean enabled = true;
            switch (i) {
                case 0: val = picket ? T("White Picket", "Beyaz Çit") : T("Rustic Rail", "Ahşap Çit"); break;
                case 1: val = beds ? T("ON", "AÇIK") : T("OFF", "KAPALI"); break;
                case 2: val = lamps ? T("ON", "AÇIK") : T("OFF", "KAPALI"); break;
                case 3: enabled = level >= GameData.minLevelForBlossom(); val = enabled ? (sakura ? T("ON", "AÇIK") : T("OFF", "KAPALI")) : "LV3"; break;
                case 4: val = barnNames[barn]; break;
                case 5: val = GameData.themeName(theme, tr); break;
                default: val = T("Apply", "Uygula"); break;
            }
            labelFit(c, names[i], 32, y + 14, 194, 10.4f, enabled ? 0xffffffff : 0x99FFFFFF, true, Paint.Align.LEFT);
            String sub;
            if (i < 4) sub = enabled ? T("Visible in live preview", "Canlı önizlemede görünür") : T("Higher level reward", "Seviye ödülü");
            else if (i == 4) sub = T("Cycles unlocked barn colors", "Açık ahır renklerini gezer");
            else if (i == 5) sub = T("Cycles unlocked themes", "Açık temaları gezer");
            else sub = T("Preset + widget sync", "Düzen + widget senkronu");
            labelFit(c, sub, 32, y + 27, 194, 7.8f, 0xffc1dcd1, false, Paint.Align.LEFT);
            boolean on = i == 0 ? picket : (i == 1 ? beds : (i == 2 ? lamps : (i == 3 && sakura)));
            pill(c, 234, y + 5, 94, 24, val, !enabled ? 0x22FFFFFF : (on ? 0x7748D696 : 0x38FFFFFF), 0xffffffff, val.length() > 10 ? 8f : 9f);
        }
        c.restore();
    }

    private String skinName(int s) {
        String[] en = {"Classic B&W", "Honey Cream", "Chocolate", "Golden", "Strawberry", "Calico", "Starry Night"};
        String[] tur = {"Klasik S/B", "Bal Kreması", "Çikolata", "Altın", "Çilek", "Calico", "Yıldızlı Gece"};
        return (tr ? tur : en)[Math.max(0, Math.min(6, s))];
    }

    private static int skinPreviewColor(int s) {
        return new int[]{0xfffffbf2, 0xfffff1d6, 0xffd9a782, 0xffffe594, 0xffffd8e8, 0xfffff9f0, 0xff30395c}[Math.max(0, Math.min(6, s))];
    }

    private static int themePreviewColor(int t) {
        return new int[]{0xff58a743, 0xffef7e56, 0xff22335e, 0xffffb6cc, 0xffe08424, 0xffa7d8ee, 0xff9b7ede, 0xff32c9b8}[Math.max(0, Math.min(GameData.THEME_COUNT - 1, t))];
    }

    private void drawLevelsPage(Canvas c) {
        drawGlassHeader(c, T("Levels & Upgrades", "Seviye & Gelişim"), T("Earn XP and coins with every tap", "Her dokunuşta XP ve altın kazan"));
        glassSurface(c, 16, 76, 328, 102, 18);
        pill(c, 28, 88, 78, 32, "LV " + level, 0xff7BE2A9, 0xff10291b, 13);
        int need = GameData.xpNeeded(level); long power = tapPower();
        labelFit(c, T("Level " + level + " Rancher", "Seviye " + level + " Çiftçi"), 118, 109, 212, 13.5f, 0xffffffff, true, Paint.Align.LEFT);
        rf.set(28, 132, 332, 148); ui.setColor(0x33FFFFFF); c.drawRoundRect(rf, 8, 8, ui);
        rf.set(28, 132, 28 + 304f * Math.min(1f, xp / (float) need), 148); ui.setColor(0xff68dfa0); c.drawRoundRect(rf, 8, 8, ui);
        labelFit(c, T("XP " + xp + " / " + need + "  •  Tap +" + power, "XP " + xp + " / " + need + "  •  Dokunuş +" + power), 28, 165, 304, 10.5f, 0xffd2efe3, false, Paint.Align.LEFT);

        glassSurface(c, 16, 188, 104, 58, 14); glassSurface(c, 128, 188, 104, 58, 14); glassSurface(c, 240, 188, 104, 58, 14);
        label(c, tr ? "ALTIN" : "COINS", 68, 208, 9.5f, 0xffc2d8ce, true, Paint.Align.CENTER);
        labelFit(c, fmt(coins), 68, 233, 88, 15, 0xffffd86b, true, Paint.Align.CENTER);
        label(c, tr ? "REKOR" : "BEST", 180, 208, 9.5f, 0xffc2d8ce, true, Paint.Align.CENTER);
        labelFit(c, fmt(highScore), 180, 233, 88, 15, 0xffffffff, true, Paint.Align.CENTER);
        label(c, tr ? "MAKS KOMBO" : "COMBO MAX", 292, 208, 8.5f, 0xffc2d8ce, true, Paint.Align.CENTER);
        label(c, "X16", 292, 233, 15, 0xff9ff5bd, true, Paint.Align.CENTER);

        glassSurface(c, 16, 256, 328, 76, 16);
        labelFit(c, T("Bell Power Upgrade", "Çan Gücü Geliştirmesi"), 28, 279, 188, 12.5f, 0xffffffff, true, Paint.Align.LEFT);
        labelFit(c, T("Lv " + powerLevel + " • Permanent tap power", "Sv " + powerLevel + " • Kalıcı dokunuş gücü"), 28, 299, 188, 9.2f, 0xffc3ded2, false, Paint.Align.LEFT);
        long cost = GameData.powerCost(powerLevel);
        boolean afford = coins >= cost;
        pill(c, 222, 269, 110, 44, cost + (tr ? " ALTIN" : " COINS"), afford ? 0xff68d896 : 0x33FFFFFF, afford ? 0xff10291b : 0xffd8e4df, 10);

        labelFit(c, T("Unlock roadmap (auto-saved)", "Ödül yol haritası (otomatik kaydedilir)"), 20, 351, 320, 11, 0xffd3efe4, true, Paint.Align.LEFT);
        String[] perks = {
            "LV2  •  " + T("Sakura Garden map", "Sakura Bahçesi haritası"),
            "LV3  •  " + T("Blossom trees + Chocolate skin", "Çiçek ağacı + Çikolata derisi"),
            "LV4  •  " + T("Golden Autumn map", "Altın Sonbahar haritası"),
            "LV6  •  " + T("Frost Valley map + Golden cow", "Buzlu Kış haritası + Altın inek"),
            "LV8  •  " + T("Lavender Hills + Strawberry cow", "Lavanta Yaylası + Çilek inek"),
            "LV10 •  " + T("Enchanted Glade + Calico cow", "Büyülü Orman + Calico inek")};
        int[] lvs = {2, 3, 4, 6, 8, 10};
        float rBottom = contentBottomY(), rStep = Math.max(14f, Math.min(27f, (rBottom - 358f) / 6f)), rH = Math.min(22f, rStep - 2f);
        for (int i = 0; i < 6; i++) {
            float y = 358f + i * rStep;
            glassSurface(c, 18, y, 324, rH, Math.min(8f, rH * 0.4f));
            labelFit(c, perks[i], 28, y + rH * 0.71f, 264, rH < 19 ? 8.2f : 9.4f, level >= lvs[i] ? 0xffffffff : 0x99FFFFFF, level >= lvs[i], Paint.Align.LEFT);
            label(c, level >= lvs[i] ? (tr ? "AÇIK" : "OK") : "LV" + lvs[i], 332, y + rH * 0.71f, rH < 19 ? 7.2f : 8f, level >= lvs[i] ? 0xff8ff0b2 : 0x99FFFFFF, true, Paint.Align.RIGHT);
        }
    }

    private float settingsItemY(int index) {
        float y = 80f;
        for (int i = 0; i < index; i++) y += SET_H[i] + 8f;
        return y;
    }
    private float settingsMaxScroll() {
        float end = settingsItemY(SET_H.length - 1) + SET_H[SET_H.length - 1];
        return Math.max(0f, end - contentBottomY());
    }

    private void drawSettingsPage(Canvas c) {
        drawGlassHeader(c, T("Liquid Glass Settings", "Liquid Glass Ayarlar"), T("Sound, moo, feel & updates", "Ses, Mö, his ve güncellemeler"));
        c.save(); c.clipRect(10, 72, 350, contentBottomY()); c.translate(0, -settingsScroll);
        drawSettingToggleRow(c, settingsItemY(0), SET_H[0], T("Language", "Dil"), tr ? "TÜRKÇE" : "ENGLISH", true, 10);
        drawSettingToggleRow(c, settingsItemY(1), SET_H[1], "Red-switch thock", thockOn ? "ON" : "OFF", thockOn, 10.5f);
        drawSliderRow(c, settingsItemY(2), SET_H[2], T("Thock volume", "Thock ses seviyesi"), Math.round(thockVolume * 100) + "%", thockVolume);
        drawSettingToggleRow(c, settingsItemY(3), SET_H[3], T("Auto moo sounds", "Otomatik Mö sesleri"), mooOn ? "ON" : "OFF", mooOn, 10.5f);
        drawSliderRow(c, settingsItemY(4), SET_H[4], T("Moo cooldown", "Mö bekleme süresi"), String.format(Locale.US, "%.1fs", mooCooldownSec), (mooCooldownSec - 3f) / 17f);
        drawSettingToggleRow(c, settingsItemY(5), SET_H[5], T("Haptics", "Titreşim"), hapticsOn ? "ON" : "OFF", hapticsOn, 10.5f);
        drawSettingToggleRow(c, settingsItemY(6), SET_H[6], T("Particles / effects", "Parçacık / efektler"), effectsOn ? "ON" : "OFF", effectsOn, 10.5f);
        boolean confirm = System.currentTimeMillis() < confirmResetUntil;
        drawSettingToggleRow(c, settingsItemY(7), SET_H[7], T("Reset progress", "İlerlemeyi sıfırla"), confirm ? T("SURE?", "EMİN?") : T("RESET", "SIFIRLA"), false, 10);
        drawSettingToggleRow(c, settingsItemY(8), SET_H[8], T("Check OTA update", "OTA güncelleme denetle"), T("CHECK", "KONTROL"), true, 10);
        drawSettingToggleRow(c, settingsItemY(9), SET_H[9], T("Manifest URL", "Manifest adresi"), getUpdateUrl(), false, 8.5f);

        float ay = settingsItemY(10);
        glassSurface(c, 18, ay, 324, SET_H[10], 18);
        label(c, "ABOUT / HAKKINDA", 32, ay + 23, 10, 0xff9ff0c0, true, Paint.Align.LEFT);
        label(c, "MooMeadow " + VERSION_NAME + " • " + T("Pixel tapper with OTA", "OTA destekli piksel oyun"), 32, ay + 43, 10.5f, 0xffe4f2ec, false, Paint.Align.LEFT);
        label(c, CREDIT, 32, ay + 69, 13.5f, 0xffffffff, true, Paint.Align.LEFT);
        label(c, T("Offline play • 10 synced widgets • x16 combo", "Çevrimdışı oyun • 10 senkron widget • x16 kombo"), 32, ay + 92, 9.5f, 0xffb8d8cb, false, Paint.Align.LEFT);
        c.restore();
    }

    private void drawSettingToggleRow(Canvas c, float y, float h, String title, String value, boolean on, float vs) {
        glassSurface(c, 18, y, 324, h, 15);
        labelFit(c, title, 32, y + h / 2f + 4.5f, 188, 12, 0xffffffff, true, Paint.Align.LEFT);
        pill(c, 226, y + (h - 30) / 2f, 102, 30, value, on ? 0x7748D696 : 0x35FFFFFF, 0xffffffff, vs);
    }

    private void drawSliderRow(Canvas c, float y, float h, String title, String value, float frac) {
        glassSurface(c, 18, y, 324, h, 15);
        labelFit(c, title, 32, y + 20, 220, 11.5f, 0xffffffff, true, Paint.Align.LEFT);
        label(c, value, 326, y + 20, 11.5f, 0xff9ff0c0, true, Paint.Align.RIGHT);
        float x0 = 42, x1 = 318, ty = y + 39;
        rf.set(x0, ty - 3, x1, ty + 3); ui.setColor(0x38FFFFFF); c.drawRoundRect(rf, 4, 4, ui);
        float tx = x0 + (x1 - x0) * clamp01(frac);
        rf.set(x0, ty - 3, tx, ty + 3); ui.setColor(0xff63dca0); c.drawRoundRect(rf, 4, 4, ui);
        rf.set(tx - 7, ty - 7, tx + 7, ty + 7); ui.setColor(0xfff2fff8); c.drawRoundRect(rf, 7, 7, ui);
        rim.setColor(0xff63dca0); rim.setStrokeWidth(2f); c.drawRoundRect(rf, 7, 7, rim);
    }

    private void drawToast(Canvas canvas) {
        if (System.currentTimeMillis() > toastUntil || toastText == null || toastText.isEmpty() || otaOpen || !introDone) return;
        float s = scaleFactor();
        canvas.save(); canvas.scale(s, s);
        ui.setTextSize(11); ui.setTypeface(fBold);
        float w = Math.min(328f, Math.max(180f, ui.measureText(toastText) + 34f));
        pill(canvas, (VW - w) / 2f, activeTab == 0 ? navPillY() - 106f : navPillY() - 42f, w, 32, toastText, 0xF22A443A, 0xffffffff, 11);
        canvas.restore();
    }
    private void toast(String s) { toastText = s; toastUntil = System.currentTimeMillis() + 2400L; postInvalidate(); }

    // ---------------- OTA Liquid Glass bottom sheet ----------------
    private float sheetTop() { return Math.max(80f, vh * 0.18f); }

    private void drawOtaSheet(Canvas canvas) {
        float s = scaleFactor();
        canvas.save(); canvas.scale(s, s);
        ui.setShader(null); ui.setColor(0xA8040C09); canvas.drawRect(0, 0, VW, vh, ui);

        float top = sheetTop(), bottom = vh - 6f, h = bottom - top;
        rf.set(8, top, 352, bottom);
        clipPath.reset(); clipPath.addRoundRect(rf, 26, 26, Path.Direction.CW);
        canvas.save(); canvas.clipPath(clipPath);
        canvas.drawBitmap(blurBgBmp, null, new Rect(0, 0, VW, vh), blurPaint);
        ui.setShader(new LinearGradient(0, top, 0, bottom, 0xCC1E3540, 0xDE0E1D24, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rf, 26, 26, ui);
        ui.setShader(null);
        if (frostShader != null) canvas.drawRect(rf, frostPaint);
        canvas.restore();
        rf.set(8, top, 352, bottom);
        rim.setColor(0xD6EEFCFF); rim.setStrokeWidth(1.5f); canvas.drawRoundRect(rf, 26, 26, rim);
        rf.set(154, top + 8, 206, top + 11); ui.setColor(0x55FFFFFF); canvas.drawRoundRect(rf, 2, 2, ui);

        rf.set(22, top + 22, 64, top + 64); ui.setColor(0xFF35C985); canvas.drawRoundRect(rf, 13, 13, ui);
        Path tri = new Path(); tri.moveTo(37, top + 33); tri.lineTo(37, top + 53); tri.lineTo(52, top + 43); tri.close();
        ui.setColor(0xff10291b); canvas.drawPath(tri, ui);

        rf.set(308, top + 20, 338, top + 50); ui.setColor(0x2EFFFFFF); canvas.drawRoundRect(rf, 15, 15, ui);
        rim.setColor(0x66FFFFFF); rim.setStrokeWidth(1f); canvas.drawRoundRect(rf, 15, 15, rim);
        label(canvas, "×", 323, top + 42, 18, 0xffffffff, false, Paint.Align.CENTER);

        String title = otaState.equals("available") || otaState.equals("downloading") || otaState.equals("ready")
                ? T("New version available", "Yeni sürüm mevcut") : T("Software update", "Sistem güncellemesi");
        labelFit(canvas, title, 76, top + 41, 224, 16.5f, 0xffffffff, true, Paint.Align.LEFT);
        labelFit(canvas, "MooMeadow  •  Elyntr47/MooMeadow", 76, top + 59, 224, 9.5f, 0xffbce8d1, false, Paint.Align.LEFT);

        float boxTop = top + 122f, boxBottom = vh - 182f;
        rf.set(20, boxTop, 340, boxBottom); ui.setColor(0x22FFFFFF); canvas.drawRoundRect(rf, 16, 16, ui);
        rim.setColor(0x45D8FFF0); rim.setStrokeWidth(1f); canvas.drawRoundRect(rf, 16, 16, rim);

        if (otaState.equals("checking")) {
            float cx = VW / 2f, cy = boxTop + (boxBottom - boxTop) * 0.38f;
            rim.setColor(0xff35D992); rim.setStrokeWidth(5f);
            canvas.drawArc(cx - 20, cy - 20, cx + 20, cy + 20, (clock * 280f) % 360f, 250f, false, rim);
            rim.setStrokeWidth(1.2f);
            label(canvas, T("Checking for updates…", "Güncellemeler denetleniyor…"), cx, cy + 42, 13, 0xffffffff, true, Paint.Align.CENTER);
            labelFit(canvas, otaMessage, cx, cy + 64, 276, 10, 0xffc2dcd0, false, Paint.Align.CENTER);
        } else if (otaState.equals("available") || otaState.equals("downloading") || otaState.equals("ready")) {
            if (otaInfo != null) {
                label(canvas, "v" + otaInfo.versionName + "  (" + otaInfo.versionCode + ")", 32, boxTop + 25, 14, 0xff8ef0bc, true, Paint.Align.LEFT);
                labelFit(canvas, T("SHA-256, package, version & signature verified before install", "SHA-256, paket, sürüm ve imza doğrulanır"), 32, boxTop + 43, 296, 9, 0xffc0dcd0, false, Paint.Align.LEFT);
                label(canvas, T("WHAT'S NEW", "YENİLİKLER"), 32, boxTop + 65, 9.5f, 0xff8ef0bc, true, Paint.Align.LEFT);
                String log = (tr && otaInfo.changelogTr != null && !otaInfo.changelogTr.isEmpty()) ? otaInfo.changelogTr : otaInfo.changelogEn;
                if (log == null || log.isEmpty()) log = "MooMeadow update";
                float startY = boxTop + 85f;
                int maxLines = Math.max(2, Math.min(9, (int) ((boxBottom - 8f - startY) / 14f)));
                drawWrapped(canvas, log, 32, startY, 296, 14f, maxLines);
            }
            if (otaState.equals("downloading")) {
                drawProgress(canvas, vh - 156f, otaProgress);
            } else if (otaState.equals("ready")) {
                labelFit(canvas, T("✓ SHA-256 verified • Ready to install", "✓ SHA-256 doğrulandı • Yüklemeye hazır"), 32, vh - 145f, 296, 11, 0xff8ef0bc, true, Paint.Align.LEFT);
            }
        } else if (otaState.equals("uptodate")) {
            label(canvas, "✓", VW / 2f, boxTop + 64, 34, 0xff35D992, true, Paint.Align.CENTER);
            label(canvas, T("You're up to date", "Uygulamanız güncel"), VW / 2f, boxTop + 96, 15, 0xffffffff, true, Paint.Align.CENTER);
            labelFit(canvas, otaMessage.replace("UP_TO_DATE:", "v"), VW / 2f, boxTop + 119, 280, 11, 0xffc2dcd0, false, Paint.Align.CENTER);
        } else {
            label(canvas, T("Update could not complete", "Güncelleme tamamlanamadı"), 32, boxTop + 28, 14, 0xffff9c8c, true, Paint.Align.LEFT);
            int maxLines = Math.max(2, Math.min(9, (int) ((boxBottom - (boxTop + 54f)) / 15f)));
            drawWrapped(canvas, otaMessage, 32, boxTop + 52, 296, 15f, maxLines);
        }

        String primary;
        if (otaState.equals("available")) primary = T("Download", "İndir");
        else if (otaState.equals("ready")) primary = T("Install", "Yükle");
        else if (otaState.equals("downloading")) primary = T("Downloading…", "İndiriliyor…");
        else if (otaState.equals("error")) primary = T("Retry", "Tekrar dene");
        else if (otaState.equals("checking")) primary = T("Cancel", "İptal");
        else primary = T("Close", "Kapat");
        boolean busy = otaState.equals("downloading");
        pill(canvas, 20, vh - 122, 320, 44, primary, busy ? 0x447A9187 : 0xFF35C985, busy ? 0xffd8e5df : 0xff0E291B, 14);
        pill(canvas, 100, vh - 68, 160, 32, T("Close", "Kapat"), 0x2EFFFFFF, 0xffffffff, 11);
        canvas.restore();
    }

    private void drawProgress(Canvas c, float y, int progress) {
        label(c, progress >= 0 ? "%" + progress : T("Downloading…", "İndiriliyor…"), 32, y, 11, 0xff8ef0bc, true, Paint.Align.LEFT);
        rf.set(32, y + 8, 328, y + 18); ui.setColor(0x33FFFFFF); c.drawRoundRect(rf, 5, 5, ui);
        float frac = progress >= 0 ? progress / 100f : (0.25f + 0.5f * (float) Math.abs(Math.sin(clock * 2.5)));
        rf.set(32, y + 8, 32 + 296f * clamp01(frac), y + 18); ui.setColor(0xff35D992); c.drawRoundRect(rf, 5, 5, ui);
    }

    private void drawWrapped(Canvas c, String text, float x, float y, float maxW, float lh, int maxLines) {
        ui.setTypeface(fReg); ui.setTextSize(10.5f); ui.setColor(0xffe4f4ec); ui.setTextAlign(Paint.Align.LEFT);
        java.util.List<String> lines = new java.util.ArrayList<>();
        String clean = text == null ? "" : text.replace("\r", "");
        String[] paragraphs = clean.split("\n");
        boolean overflow = false;
        for (String paragraph : paragraphs) {
            String trimmed = paragraph.trim();
            if (trimmed.isEmpty()) continue;
            String line = "";
            for (String word : trimmed.split(" ")) {
                String next = line.isEmpty() ? word : line + " " + word;
                if (ui.measureText(next) > maxW && !line.isEmpty()) {
                    lines.add(line);
                    if (lines.size() > maxLines + 1) { overflow = true; break; }
                    line = word;
                } else {
                    line = next;
                }
            }
            if (!overflow) {
                lines.add(line);
                if (lines.size() > maxLines) { overflow = true; break; }
            } else break;
        }
        if (lines.isEmpty()) lines.add("");
        int count = Math.min(maxLines, lines.size());
        if (count < lines.size()) overflow = true;
        for (int row = 0; row < count; row++) {
            String line = lines.get(row);
            if (row == count - 1 && overflow) line = ellipsize(line, maxW - 4f, 10.5f, false) + "…";
            else line = ellipsize(line, maxW, 10.5f, false);
            c.drawText(line, x, y + row * lh, ui);
        }
    }

    // ---------------- Touch handling ----------------
    @Override public boolean onTouchEvent(MotionEvent e) {
        int act = e.getActionMasked();
        float s = scaleFactor();
        float vx = e.getX() / s, vy = e.getY() / s;

        if (otaOpen) {
            if (act == MotionEvent.ACTION_DOWN) handleOtaTap(vx, vy);
            return true;
        }
        if (!introDone) {
            if (act == MotionEvent.ACTION_DOWN) { skipIntro(); vibrateTick(); }
            return true;
        }
        if (draggingPill) {
            handlePillGesture(e);
            return true;
        }

        float pillY = navPillY();
        if (act == MotionEvent.ACTION_DOWN && vy >= pillY - 10f && vy <= pillY + 64f && vx >= 26f && vx <= 334f) {
            beginPillGesture(e, vx, vy);
            return true;
        }
        if (act == MotionEvent.ACTION_DOWN && vy >= pillY - 10f) {
            resetPageTouches();
            return true;
        }

        if (activeTab == 3) { dispatchSettingsTouch(e); return true; }
        if (activeTab == 1) { dispatchGardenTouch(e); return true; }
        if (activeTab == 2) { if (act == MotionEvent.ACTION_DOWN) handleLevelsTap(vx, vy); return true; }

        if (act == MotionEvent.ACTION_UP) { performClick(); return true; }
        if (act != MotionEvent.ACTION_DOWN && act != MotionEvent.ACTION_POINTER_DOWN) return true;
        int pi = e.getActionIndex();
        float tx = e.getX(pi) / s, ty = e.getY(pi) / s;
        if (ty >= 8 && ty <= 48) {
            if (tx >= 244 && tx <= 294) {
                thockOn = !thockOn; prefs.edit().putBoolean("thock_on", thockOn).apply();
                if (thockOn) sound.playThock(true, thockVolume);
                vibrateTap(); return true;
            }
            if (tx >= 300 && tx <= 352) {
                tr = !tr; prefs.edit().putInt("lang_tr", tr ? 1 : 0).apply();
                sound.playThock(thockOn, thockVolume); vibrateTap(); return true;
            }
        }
        float fy = navPillY() - 54f;
        if (tx >= 250 && tx <= 352 && ty >= fy && ty <= fy + 44) { manualMoo(tx, ty); return true; }
        if (tx >= 8 && tx <= 88 && ty >= fy && ty <= fy + 44) { cycleFarmSkin(); return true; }
        if (tx >= 94 && tx <= 198 && ty >= fy && ty <= fy + 44) { cycleFarmMap(); return true; }
        doTap(tx, ty);
        return true;
    }

    @Override public boolean performClick() {
        super.performClick();
        return true;
    }

    private void beginPillGesture(MotionEvent e, float vx, float vy) {
        draggingPill = true; pillMoved = false;
        pillPointerId = e.getPointerId(e.getActionIndex());
        pillDownX = vx; pillDownY = vy;
        thumbTarget = Math.max(68f, Math.min(296f, vx));
        int initial = nearestTab(vx);
        previewTab(initial);
        resetPageTouches();
        vibrateTick();
    }

    private void handlePillGesture(MotionEvent e) {
        int act = e.getActionMasked();
        if (act == MotionEvent.ACTION_POINTER_DOWN && e.getPointerId(e.getActionIndex()) != pillPointerId) return;
        if (act == MotionEvent.ACTION_POINTER_UP && e.getPointerId(e.getActionIndex()) != pillPointerId) return;
        if (act == MotionEvent.ACTION_CANCEL) {
            draggingPill = false; pillPointerId = -1; thumbTarget = tabCenter(activeTab); return;
        }
        int idx = e.findPointerIndex(pillPointerId);
        if (idx < 0) { draggingPill = false; pillPointerId = -1; thumbTarget = tabCenter(activeTab); return; }
        float vx = e.getX(idx) / scaleFactor(), vy = e.getY(idx) / scaleFactor();

        if (act == MotionEvent.ACTION_MOVE) {
            if (Math.abs(vx - pillDownX) > 5f || Math.abs(vy - pillDownY) > 5f) pillMoved = true;
            float py = navPillY();
            if (vy >= py - 64f && vy <= py + 92f) {
                thumbTarget = Math.max(68f, Math.min(296f, vx));
                previewTab(nearestTab(thumbTarget));
            }
        } else if (act == MotionEvent.ACTION_UP) {
            int chosen = nearestTab(thumbTarget);
            activeTab = chosen;
            thumbTarget = tabCenter(chosen);
            draggingPill = false; pillPointerId = -1;
            sound.playThock(thockOn, thockVolume * 0.8f);
            vibrateTap();
            resetPageTouches();
        }
    }

    private void previewTab(int idx) {
        if (idx == activeTab) return;
        activeTab = idx;
        resetPageTouches();
        vibrateTick();
    }

    private void selectTabDirect(int idx) {
        activeTab = Math.max(0, Math.min(3, idx));
        thumbTarget = tabCenter(activeTab);
        resetPageTouches();
        postInvalidate();
    }

    private void resetPageTouches() {
        draggingSlider = 0; draggingProp = -1; pagePointerId = -1; touchDownVirtualY = 0f; touchMoved = false;
    }

    private void dispatchSettingsTouch(MotionEvent e) {
        int act = e.getActionMasked();
        float s = scaleFactor();
        if (act == MotionEvent.ACTION_DOWN) {
            pagePointerId = e.getPointerId(e.getActionIndex());
            handleSettingsTouch(act, e.getX(e.getActionIndex()) / s, e.getY(e.getActionIndex()) / s);
        } else if (act == MotionEvent.ACTION_MOVE) {
            int pi = pagePointerId >= 0 ? e.findPointerIndex(pagePointerId) : 0;
            if (pi >= 0) handleSettingsTouch(act, e.getX(pi) / s, e.getY(pi) / s);
        } else if (act == MotionEvent.ACTION_UP) {
            if (pagePointerId < 0 || e.getPointerId(e.getActionIndex()) == pagePointerId) {
                int pi = Math.max(0, e.getActionIndex());
                handleSettingsTouch(act, e.getX(pi) / s, e.getY(pi) / s);
            }
            pagePointerId = -1;
        } else if (act == MotionEvent.ACTION_CANCEL || (act == MotionEvent.ACTION_POINTER_UP && pagePointerId == e.getPointerId(e.getActionIndex()))) {
            handleSettingsTouch(MotionEvent.ACTION_CANCEL, 0, 0);
            pagePointerId = -1;
        }
    }

    private void dispatchGardenTouch(MotionEvent e) {
        int act = e.getActionMasked();
        float s = scaleFactor();
        if (act == MotionEvent.ACTION_DOWN) {
            pagePointerId = e.getPointerId(e.getActionIndex());
            handleGardenTouch(act, e.getX(e.getActionIndex()) / s, e.getY(e.getActionIndex()) / s);
        } else if (act == MotionEvent.ACTION_MOVE) {
            int pi = pagePointerId >= 0 ? e.findPointerIndex(pagePointerId) : 0;
            if (pi >= 0) handleGardenTouch(act, e.getX(pi) / s, e.getY(pi) / s);
        } else if (act == MotionEvent.ACTION_UP) {
            if (pagePointerId < 0 || e.getPointerId(e.getActionIndex()) == pagePointerId) {
                int pi = Math.max(0, e.getActionIndex());
                handleGardenTouch(act, e.getX(pi) / s, e.getY(pi) / s);
            }
            pagePointerId = -1;
        } else if (act == MotionEvent.ACTION_CANCEL || (act == MotionEvent.ACTION_POINTER_UP && pagePointerId == e.getPointerId(e.getActionIndex()))) {
            handleGardenTouch(MotionEvent.ACTION_CANCEL, 0, 0);
            pagePointerId = -1;
        }
    }

    private void doTap(float x, float y) {
        long now = System.currentTimeMillis();
        streak = (comboLeft > 0f && now - lastTapMs <= comboWindow() * 1000L) ? streak + 1 : 1;
        lastTapMs = now;
        comboLeft = comboWindow();
        lastMult = mult;
        mult = GameRules.multiplierForStreak(streak);
        long gained = mult * tapPower();
        int oldLevel = level;
        int xpGain = GameRules.xpForMultiplier(mult);
        GameData.addReward(prefs, gained, xpGain);
        syncFromPrefs();
        widgetDirty = true;

        boolean mooPlayed = false;
        if (level > oldLevel) {
            levelBannerValue = level; levelBannerLeft = 2.4f;
            if (mooOn) { sound.playMoo(); lastMooMs = now; mooPlayed = true; }
        }
        squashAge = 0f; happyLeft = 0.28f;
        if (effectsOn) {
            int count = 4 + Math.min(10, mult / 2);
            for (int i = 0; i < count; i++) addParticle(x + rng.nextInt(22) - 11, y + 4, 0);
            for (int i = 0; i < 2 + mult / 5; i++) addParticle(x + rng.nextInt(24) - 12, y, 1);
            addFloat(x, Math.max(98f, Math.min(navPillY() - 72f, y - 28)), "+" + gained + (mult > 1 ? " X" + mult : ""), mult >= 4 ? 3 : 2);
        }
        if (mult > lastMult) comboBannerLeft = 1.1f;
        sound.playThock(thockOn, thockVolume); vibrateTap();

        float elapsed = now - lastMooMs;
        boolean cooldownMoo = elapsed >= cooldownMs();
        boolean milestoneMoo = mooOn && mult > lastMult && (mult == 4 || mult == 8 || mult == 12 || mult == 16) && elapsed >= Math.min(2600f, cooldownMs() * 0.45f);
        if (!mooPlayed && mooOn && (cooldownMoo || milestoneMoo)) { sound.playMoo(); lastMooMs = now; }
    }

    private void manualMoo(float x, float y) {
        long now = System.currentTimeMillis();
        if (now - lastManualMooMs < 1800L) { toast(T("Moo is resting for a moment", "Mö biraz nefesleniyor")); return; }
        lastManualMooMs = now; lastMooMs = now; happyLeft = 0.45f;
        sound.playMoo(); vibrateTap();
        if (effectsOn) {
            float gy = groundYCurrent < 0 ? vh * 0.56f : groundYCurrent;
            for (int i = 0; i < 7; i++) addParticle(160 + rng.nextInt(40), gy - 95, 1);
            addFloat(VW / 2f, gy - 160, tr ? "MÖ!" : "MOO!", 3);
        }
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

    private void cycleFarmMap() {
        int next = theme;
        for (int step = 1; step <= GameData.THEME_COUNT; step++) {
            int cand = (theme + step) % GameData.THEME_COUNT;
            if (level >= GameData.minLevelForTheme(cand)) { next = cand; break; }
        }
        prefs.edit().putInt("theme", next).apply(); syncFromPrefs();
        pushWidgets(System.currentTimeMillis());
        toast(GameData.themeName(next, tr)); sound.playThock(thockOn, thockVolume); vibrateTap();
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
            for (int i = 3; i <= 5; i++) { int px = propPrefX(i), py = propPrefY(i); if (x >= px - 14 && x <= px + 16 && y >= py - 8 && y <= py + 36) return i; }
        }
        if (beds) {
            for (int i = 1; i <= 2; i++) { int px = propPrefX(i), py = propPrefY(i); if (x >= px - 5 && x <= px + 63 && y >= py - 10 && y <= py + 22) return i; }
        }
        if (sakura) {
            for (int i = 6; i <= 7; i++) { int px = propPrefX(i), py = propPrefY(i); if (x >= px - 30 && x <= px + 38 && y >= py - 28 && y <= py + 28) return i; }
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
            if (vy >= sy + 38f && vy <= sy + 74f) {
                int idx = Math.round((vx - 34f) / 48f);
                if (idx >= 0 && idx < GameData.SKIN_COUNT && Math.abs(vx - (34 + idx * 48f)) <= 23f) { selectSkin(idx); return; }
            }
            if (vy >= gardenListTop() && vy <= gardenListBottom()) {
                touchStartY = vy; scrollStart = gardenScroll; touchDownVirtualY = vy + gardenScroll; touchMoved = false;
            }
            return;
        }
        if (act == MotionEvent.ACTION_MOVE) {
            if (draggingProp > 0) {
                float nx = vx + propOffsetX, ny = vy + propOffsetY;
                if (draggingProp <= 2) { nx = Math.max(0, Math.min(VW - 58, nx)); ny = Math.max(150, Math.min(Math.min(290f, gardenSheetY() - 34f), ny)); }
                else if (draggingProp <= 5) { nx = Math.max(12, Math.min(VW - 14, nx)); ny = Math.max(80, Math.min(Math.min(255f, gardenSheetY() - 44f), ny)); }
                else { nx = Math.max(36, Math.min(VW - 38, nx)); ny = Math.max(84, Math.min(Math.min(250f, gardenSheetY() - 40f), ny)); }
                prefs.edit().putInt(propKeyX(draggingProp), Math.round(nx)).putInt(propKeyY(draggingProp), Math.round(ny)).apply();
                widgetDirty = true;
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
            touchDownVirtualY = 0f;
        }
    }

    private void selectSkin(int idx) {
        if (!GameData.skinUnlocked(prefs, idx)) { toast(GameData.skinUnlockLabel(idx, tr)); vibrateTick(); return; }
        prefs.edit().putInt("cow_skin", idx).apply(); syncFromPrefs(); pushWidgets(System.currentTimeMillis());
        happyLeft = 0.3f; sound.playThock(thockOn, thockVolume); vibrateTap(); toast(skinName(idx));
    }

    private void handleGardenListTap(float vx, float contentY) {
        for (int i = 0; i < 7; i++) {
            float y = gardenItemY(i);
            if (contentY < y || contentY > y + 34f) continue;
            SharedPreferences.Editor e = prefs.edit();
            if (i == 0) e.putBoolean("decor_picket", !picket);
            else if (i == 1) e.putBoolean("decor_beds", !beds);
            else if (i == 2) e.putBoolean("decor_lamps", !lamps);
            else if (i == 3) {
                if (level < GameData.minLevelForBlossom()) { toast("LV3 • " + T("level required", "seviye gerekli")); return; }
                e.putBoolean("decor_sakura", !sakura);
            } else if (i == 4) {
                int next = barn;
                for (int st = 1; st <= 3; st++) { int cand = (barn + st) % 3; if (level >= GameData.minLevelForBarn(cand)) { next = cand; break; } }
                e.putInt("barn_variant", next);
            } else if (i == 5) {
                int next = theme;
                for (int st = 1; st <= GameData.THEME_COUNT; st++) { int cand = (theme + st) % GameData.THEME_COUNT; if (level >= GameData.minLevelForTheme(cand)) { next = cand; break; } }
                e.putInt("theme", next);
            } else {
                FarmDecor.applyPreset(prefs, (prefs.getInt("layout_preset", 0) + 1) % 2);
                gardenScroll = Math.min(gardenScroll, gardenMaxScroll());
                syncFromPrefs(); pushWidgets(System.currentTimeMillis());
                sound.playThock(thockOn, thockVolume); vibrateTap(); return;
            }
            e.apply(); syncFromPrefs(); pushWidgets(System.currentTimeMillis());
            sound.playThock(thockOn, thockVolume); vibrateTap(); return;
        }
    }

    private void handleLevelsTap(float vx, float vy) {
        if (vy >= 256 && vy <= 332) {
            long cost = GameData.powerCost(powerLevel);
            if (coins < cost) { toast(T("Not enough coins (" + cost + ")", "Yeterli altın yok (" + cost + ")")); vibrateTick(); return; }
            powerLevel++;
            prefs.edit().putLong("coins", coins - cost).putInt("power_level", powerLevel).apply();
            syncFromPrefs(); pushWidgets(System.currentTimeMillis());
            sound.playThock(thockOn, thockVolume); vibrateTap();
        }
    }

    private void handleSettingsTouch(int act, float vx, float vy) {
        if (act == MotionEvent.ACTION_DOWN) {
            touchStartY = vy; scrollStart = settingsScroll; touchDownVirtualY = vy + settingsScroll; touchMoved = false; draggingSlider = 0;
            float y2 = settingsItemY(2) + 39 - settingsScroll, y4 = settingsItemY(4) + 39 - settingsScroll;
            if (vy >= settingsItemY(2) - settingsScroll && vy <= settingsItemY(2) + SET_H[2] - settingsScroll && Math.abs(vy - y2) <= 22f) { draggingSlider = 1; setVolumeFromX(vx); }
            else if (vy >= settingsItemY(4) - settingsScroll && vy <= settingsItemY(4) + SET_H[4] - settingsScroll && Math.abs(vy - y4) <= 22f) { draggingSlider = 2; setCooldownFromX(vx); }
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
            if (act == MotionEvent.ACTION_UP && !touchMoved && draggingSlider == 0 && touchDownVirtualY > 0) handleSettingsTap(vx, touchDownVirtualY);
            draggingSlider = 0; touchDownVirtualY = 0f;
        }
    }

    private void setVolumeFromX(float vx) {
        thockVolume = Math.max(0f, Math.min(1f, (vx - 42f) / 276f));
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
                    if (now < confirmResetUntil) {
                        GameData.resetProgress(prefs); FarmDecor.defaults(prefs, prefs.edit()); confirmResetUntil = 0;
                        resetSessionCombo(); gardenScroll = 0; settingsScroll = 0; syncFromPrefs(); pushWidgets(now);
                        toast(T("Progress reset; settings kept", "İlerleme sıfırlandı; ayarlar korundu"));
                    } else {
                        confirmResetUntil = now + 3500L;
                        toast(T("Tap again within 3.5s to confirm", "Onaylamak için 3,5 sn içinde tekrar dokun"));
                    }
                    break;
                case 8: startOtaCheck(); break;
                case 9: openManifestUrlDialog(); break;
                default: break;
            }
            sound.playThock(thockOn, thockVolume); vibrateTap(); postInvalidate(); return;
        }
    }
    private void resetSessionCombo() { streak = 0; mult = 1; comboLeft = 0; }

    private String getUpdateUrl() {
        String fallback = UpdateManager.DEFAULT_URL;
        String u = prefs.getString("update_url", fallback);
        if (u == null || u.trim().isEmpty() || u.contains("enessayar/moo-meadow") || u.contains("enessayar/mooMeadow")) {
            prefs.edit().putString("update_url", fallback).apply();
            return fallback;
        }
        try { URL parsed = new URL(u); if (!"https".equalsIgnoreCase(parsed.getProtocol()) || parsed.getHost().isEmpty()) throw new Exception(); }
        catch (Exception ex) { prefs.edit().putString("update_url", fallback).apply(); return fallback; }
        return u.trim();
    }

    private void openManifestUrlDialog() {
        AlertDialog.Builder b = new AlertDialog.Builder(getContext(), android.R.style.Theme_Material_Dialog_Alert);
        b.setTitle(T("HTTPS update manifest URL", "HTTPS güncelleme manifest adresi"));
        final EditText input = new EditText(getContext());
        input.setSingleLine(true); input.setText(getUpdateUrl()); input.setTextSize(12);
        input.setSelection(0, input.getText().length());
        b.setView(input);
        b.setPositiveButton(T("Save", "Kaydet"), (d, w) -> {
            String u = input.getText().toString().trim();
            try {
                URL parsed = new URL(u);
                if (!"https".equalsIgnoreCase(parsed.getProtocol()) || parsed.getHost().isEmpty()) throw new Exception();
                prefs.edit().putString("update_url", u).apply();
                toast(T("Manifest URL saved", "Manifest adresi kaydedildi"));
            } catch (Exception ex) { toast(T("Only valid HTTPS URLs are allowed", "Yalnızca geçerli HTTPS adresleri kabul edilir")); }
        });
        b.setNeutralButton(T("Default", "Varsayılan"), (d, w) -> { prefs.edit().putString("update_url", UpdateManager.DEFAULT_URL).apply(); toast("Default manifest restored"); });
        b.setNegativeButton(T("Cancel", "Vazgeç"), null);
        b.show();
    }

    // ---------------- OTA callbacks & actions ----------------
    void startOtaCheck() {
        otaOpen = true; otaProgress = 0; otaState = "checking"; readySha256 = ""; installPermissionPending = false;
        otaMessage = T("Contacting release server…", "Sunucuya bağlanılıyor…");
        updater.check(getContext(), getUpdateUrl(), this);
        postInvalidate();
    }

    private void handleOtaTap(float vx, float vy) {
        float top = sheetTop();
        if (vy < top) { closeOta(); return; }
        if (vx >= 302 && vx <= 344 && vy >= top + 14 && vy <= top + 56) { closeOta(); return; }
        if (vy >= vh - 70 && vy <= vh - 32 && vx >= 94 && vx <= 266) { closeOta(); return; }
        if (vy >= vh - 126 && vy <= vh - 74 && vx >= 16 && vx <= 344) {
            if (otaState.equals("available") && otaInfo != null) {
                readySha256 = otaInfo.sha256; otaState = "downloading"; otaProgress = 0;
                updater.download(getContext(), otaInfo, this); postInvalidate();
            } else if (otaState.equals("ready")) tryInstall();
            else if (otaState.equals("error")) startOtaCheck();
            else if (otaState.equals("checking")) closeOta();
            else closeOta();
        }
    }

    private void closeOta() {
        updater.cancel();
        otaOpen = false; installPermissionPending = false; readySha256 = ""; otaState = "idle";
        postInvalidate();
    }

    private void tryInstall() {
        if (readySha256.isEmpty()) {
            otaState = "error"; otaMessage = "Downloaded APK verification token is missing. Download again."; postInvalidate(); return;
        }
        if (Build.VERSION.SDK_INT >= 26 && !getContext().getPackageManager().canRequestPackageInstalls()) {
            installPermissionPending = true;
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getContext().getPackageName())).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                getContext().startActivity(i);
                toast(T("Allow installs, then return to finish", "İzin verin; bitirmek için uygulamaya dönün"));
            } catch (Exception e) {
                installPermissionPending = false;
                otaState = "error"; otaMessage = "Could not open unknown-app install settings: " + e.getMessage(); postInvalidate();
            }
            return;
        }
        installPermissionPending = false;
        try { updater.install(getContext(), readySha256); }
        catch (Exception e) { otaState = "error"; otaMessage = e.getMessage() == null ? "Installer unavailable" : e.getMessage(); postInvalidate(); }
    }

    @Override public void onChecking() { if (!released) { otaState = "checking"; postInvalidate(); } }
    @Override public void onFound(UpdateManager.ReleaseInfo info) { if (!released && otaOpen) { otaInfo = info; otaState = "available"; readySha256 = info.sha256; postInvalidate(); } }
    @Override public void onProgress(int percent) { if (!released && otaOpen) { otaProgress = percent; postInvalidate(); } }
    @Override public void onReady() { if (!released && otaOpen && otaState.equals("downloading")) { otaProgress = 100; otaState = "ready"; postInvalidate(); } }
    @Override public void onError(String message) {
        if (released || !otaOpen) return;
        if (message != null && message.startsWith("UP_TO_DATE:")) { otaState = "uptodate"; otaMessage = message; }
        else { otaState = "error"; otaMessage = message == null ? "Unknown error" : message; readySha256 = ""; }
        postInvalidate();
    }

    boolean handleBack() {
        if (otaOpen) { closeOta(); return true; }
        if (!introDone) { skipIntro(); return true; }
        if (activeTab != 0) { selectTabDirect(0); return true; }
        return false;
    }

    private void vibrateTap() {
        if (!hapticsOn) return;
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                if (vibrator != null && vibrator.hasVibrator()) vibrator.vibrate(VibrationEffect.createOneShot(11L, 55));
            } else if (vibrator != null && vibrator.hasVibrator()) vibrator.vibrate(11L);
            else performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        } catch (Exception e) { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); }
    }

    private void vibrateTick() {
        if (!hapticsOn) return;
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                if (vibrator != null && vibrator.hasVibrator()) vibrator.vibrate(VibrationEffect.createOneShot(7L, 35));
                else performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            } else if (vibrator != null && vibrator.hasVibrator()) vibrator.vibrate(7L);
        } catch (Exception e) { performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); }
    }

    void resumeGame() {
        if (released) return;
        syncFromPrefs();
        if (System.currentTimeMillis() - lastTapMs > comboWindow() * 1000L) resetCombo();
        running = true; lastFrameNanos = 0L;
        if (installPermissionPending && (Build.VERSION.SDK_INT < 26 || getContext().getPackageManager().canRequestPackageInstalls())) {
            installPermissionPending = false;
            if (otaOpen && otaState.equals("ready")) post(this::tryInstall);
        }
        postInvalidateOnAnimation();
    }

    void pauseGame() {
        running = false;
        draggingPill = false; pillPointerId = -1; thumbTarget = tabCenter(activeTab);
        pushWidgets(System.currentTimeMillis());
    }

    void release() {
        if (released) return;
        released = true; running = false;
        updater.release();
        sound.release();
    }
}
