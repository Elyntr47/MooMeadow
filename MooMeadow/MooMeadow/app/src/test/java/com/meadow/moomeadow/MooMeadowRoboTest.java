package com.meadow.moomeadow;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.app.Application;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Looper;
import android.widget.FrameLayout;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MooMeadowRoboTest {
    private Application app;
    private File outDir;

    @Before public void setUp() {
        app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences(GameData.PREFS, Context.MODE_PRIVATE).edit().clear().commit();
        outDir = new File("/tmp/moo-screenshots");
        outDir.mkdirs();
    }

    private static void field(Object target, String name, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }
    private static Object field(Object target, String name) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(target);
    }
    private static Object call(Object target, String name, Class<?>[] types, Object... args) throws Exception {
        Method m = target.getClass().getDeclaredMethod(name, types);
        m.setAccessible(true);
        return m.invoke(target, args);
    }
    private static void step(FarmGameView v, float seconds) throws Exception {
        int frames = Math.max(1, Math.round(seconds / 0.016f));
        long now = System.currentTimeMillis();
        for (int i = 0; i < frames; i++) call(v, "update", new Class<?>[]{float.class, long.class}, 0.016f, now + i * 16L);
    }
    private static void touch(FarmGameView v, int action, float vx, float vy, long down, long event) {
        float s = v.getWidth() / 360f;
        android.view.MotionEvent e = android.view.MotionEvent.obtain(down, event, action, vx * s, vy * s, 0);
        v.dispatchTouchEvent(e);
        e.recycle();
    }

    private FarmGameView newView() throws Exception {
        FarmGameView v = new FarmGameView(app);
        v.layout(0, 0, 720, 1280); // virtual 360x640, scale 2x
        return v;
    }

    private void drawTo(FarmGameView v, String name) throws Exception {
        shadowOf(Looper.getMainLooper()).idle();
        Bitmap b = Bitmap.createBitmap(720, 1280, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        v.draw(c);
        File f = new File(outDir, name + ".png");
        try (FileOutputStream fos = new FileOutputStream(f)) { b.compress(Bitmap.CompressFormat.PNG, 100, fos); }
        b.recycle();
    }

    @Test public void introSkipDoesNotAwardTapAndAutoCompletesFast() throws Exception {
        FarmGameView v = newView();
        float navY = (Float) call(v, "navPillY", new Class<?>[0]);
        assertTrue(navY > 500);
        drawTo(v, "intro_start");
        // Advance to 0.90 seconds for a mid-sequence visual checkpoint.
        step(v, 0.90f);
        drawTo(v, "intro_090");

        touch(v, android.view.MotionEvent.ACTION_DOWN, 180, 300, 1, 1);
        assertEquals(Boolean.TRUE, field(v, "introDone"));
        assertEquals(0L, (long) field(v, "score"));
        touch(v, android.view.MotionEvent.ACTION_UP, 180, 300, 1, 20);

        long down = 100;
        touch(v, android.view.MotionEvent.ACTION_DOWN, 180, 300, down, down);
        touch(v, android.view.MotionEvent.ACTION_UP, 180, 300, down, down + 20);
        assertTrue((Long) field(v, "score") > 0L);
        v.release();

        FarmGameView auto = newView();
        step(auto, 2.4f);
        assertEquals(Boolean.TRUE, field(auto, "introDone"));
        auto.release();
    }

    @Test public void pillTapScrubAndSpringStayInCapsule() throws Exception {
        FarmGameView v = newView();
        touch(v, android.view.MotionEvent.ACTION_DOWN, 180, 300, 1, 1);
        touch(v, android.view.MotionEvent.ACTION_UP, 180, 300, 1, 5);
        float py = (Float) call(v, "navPillY", new Class<?>[0]);

        // Tap Settings tab at center x=296.
        touch(v, android.view.MotionEvent.ACTION_DOWN, 296, py + 26, 10, 10);
        touch(v, android.view.MotionEvent.ACTION_UP, 296, py + 26, 10, 30);
        assertEquals(3, (int) field(v, "activeTab"));
        step(v, 0.6f);
        assertEquals(296f, (Float) field(v, "thumbPos"), 0.5f);
        drawTo(v, "settings_tab");

        // Scrub Settings -> Garden -> Farm in one continuous drag without premature release.
        long t = 1000;
        android.view.MotionEvent down = android.view.MotionEvent.obtain(t, t, android.view.MotionEvent.ACTION_DOWN, 296 * 2, (py + 26) * 2, 0);
        v.dispatchTouchEvent(down); down.recycle();
        assertEquals(Boolean.TRUE, field(v, "draggingPill"));
        float[] xs = {260, 220, 180, 142, 100, 68};
        for (int i = 0; i < xs.length; i++) {
            android.view.MotionEvent mv = android.view.MotionEvent.obtain(t, t + 20 + i * 20, android.view.MotionEvent.ACTION_MOVE, xs[i] * 2, (py + 26) * 2, 0);
            v.dispatchTouchEvent(mv); mv.recycle();
            assertEquals(Boolean.TRUE, field(v, "draggingPill"));
            step(v, 0.025f);
        }
        assertEquals(0, (int) field(v, "activeTab"));
        drawTo(v, "pill_drag_mid");
        android.view.MotionEvent up = android.view.MotionEvent.obtain(t, t + 200, android.view.MotionEvent.ACTION_UP, 68 * 2, (py + 26) * 2, 0);
        v.dispatchTouchEvent(up); up.recycle();
        assertEquals(Boolean.FALSE, field(v, "draggingPill"));
        step(v, 0.7f);
        assertEquals(68f, (Float) field(v, "thumbPos"), 0.5f);
        v.release();
    }

    @Test public void comboReachesX16AndResetsAfterWindow() throws Exception {
        FarmGameView v = newView();
        touch(v, android.view.MotionEvent.ACTION_DOWN, 180, 300, 1, 1);
        for (int i = 0; i < 45; i++) {
            long now = System.currentTimeMillis();
            call(v, "doTap", new Class<?>[]{float.class, float.class}, 180f + (i % 3), 280f);
        }
        assertEquals(16, (int) field(v, "mult"));
        assertEquals(45, (int) field(v, "streak"));
        drawTo(v, "farm_combo_x16");
        step(v, 2.0f);
        assertEquals(1, (int) field(v, "mult"));
        v.release();
    }

    @Test public void skinPropPersistenceAndResetPreserveUserSettings() throws Exception {
        FarmGameView v = newView();
        touch(v, android.view.MotionEvent.ACTION_DOWN, 180, 300, 1, 1);
        varPrefsSetLevel(app, 12, 25000);
        v.syncFromPrefs();
        call(v, "selectSkin", new Class<?>[]{int.class}, 6);
        assertEquals(6, (int) app.getSharedPreferences(GameData.PREFS, 0).getInt("cow_skin", -1));

        call(v, "selectTabDirect", new Class<?>[]{int.class}, 1);
        step(v, 0.5f);
        drawTo(v, "garden_customized");

        // Drag first flower bed from around (40,214) to a new position and persist it.
        call(v, "handleGardenTouch", new Class<?>[]{int.class, float.class, float.class}, android.view.MotionEvent.ACTION_DOWN, 40f, 214f);
        call(v, "handleGardenTouch", new Class<?>[]{int.class, float.class, float.class}, android.view.MotionEvent.ACTION_MOVE, 82f, 194f);
        call(v, "handleGardenTouch", new Class<?>[]{int.class, float.class, float.class}, android.view.MotionEvent.ACTION_UP, 82f, 194f);
        float lb = (Float) call(v, "gardenListBottom", new Class<?>[0]);
        for (int i = 0; i < 4; i++) assertTrue((Float) call(v, "gardenItemY", new Class<?>[]{int.class}, i) + 34f <= lb);
        assertTrue((Float) call(v, "gardenItemY", new Class<?>[]{int.class}, 4) > lb);
        int sig0 = FarmDecor.positionSignature(app.getSharedPreferences(GameData.PREFS, 0));
        app.getSharedPreferences(GameData.PREFS, 0).edit().putInt("lamp2y", 199).commit();
        int sigLamp2Y = FarmDecor.positionSignature(app.getSharedPreferences(GameData.PREFS, 0));
        app.getSharedPreferences(GameData.PREFS, 0).edit().putInt("sak2y", 201).commit();
        assertNotEquals(sig0, sigLamp2Y);
        assertNotEquals(sigLamp2Y, FarmDecor.positionSignature(app.getSharedPreferences(GameData.PREFS, 0)));

        int movedX = app.getSharedPreferences(GameData.PREFS, 0).getInt("bed1x", 18);
        assertNotEquals(18, movedX);

        FarmGameView second = new FarmGameView(app);
        assertEquals(6, (int) field(second, "skin"));
        assertEquals(movedX, app.getSharedPreferences(GameData.PREFS, 0).getInt("bed1x", -1));

        SharedPreferencesHolder.settings(app);
        GameData.resetProgress(app.getSharedPreferences(GameData.PREFS, 0));
        android.content.SharedPreferences p = app.getSharedPreferences(GameData.PREFS, 0);
        assertEquals(0L, p.getLong("score", -1));
        assertEquals(1, p.getInt("level", -1));
        assertEquals(0, p.getInt("cow_skin", -1));
        assertFalse(p.getBoolean("thock_on", true));
        assertEquals(1, p.getInt("lang_tr", 0));
        assertEquals(0.3f, p.getFloat("thock_volume", -1), 0.001f);
        assertEquals(18, p.getInt("bed1x", -1));
        second.release();
        v.release();
    }

    private static void varPrefsSetLevel(Context c, int level, long score) {
        c.getSharedPreferences(GameData.PREFS, 0).edit().putInt("level", level).putInt("xp", 10).putLong("score", score).putLong("high_score", score).commit();
    }

    private static final class SharedPreferencesHolder {
        static void settings(Context c) {
            c.getSharedPreferences(GameData.PREFS, 0).edit().putBoolean("thock_on", false).putInt("lang_tr", 1).putFloat("thock_volume", 0.3f).commit();
        }
    }

    @Test public void otaManifestParsingRejectsPlaceholdersAndHttp() throws Exception {
        UpdateManager um = new UpdateManager();
        try {
            File hf = new File(app.getCacheDir(), "sha-test.bin");
            try (FileOutputStream fos = new FileOutputStream(hf)) { fos.write("hello".getBytes("UTF-8")); }
            assertEquals("2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824", UpdateManager.sha256(hf));
            hf.delete();
        } catch (Exception e) { fail("SHA-256 file helper failed: " + e.getMessage()); }
        assertEquals("application/vnd.android.package-archive", new LocalApkProvider().getType(LocalApkProvider.apkUri(app)));
        assertNull(new LocalApkProvider().getType(android.net.Uri.parse("content://x.files/evil.apk")));
        Method parse = UpdateManager.class.getDeclaredMethod("parseManifest", JSONObject.class);
        parse.setAccessible(true);
        JSONObject valid = new JSONObject().put("version_code", 10301).put("version_name", "1.3.1")
                .put("apk_url", "https://github.com/Elyntr47/MooMeadow/releases/download/v1.3.1/MooMeadow-debug.apk")
                .put("sha256", "2b648197d920ed6a68fa436a3b0cb96361e2dd1376067acdabbcb48c3d66926e");
        UpdateManager.ReleaseInfo info = (UpdateManager.ReleaseInfo) parse.invoke(um, valid);
        assertEquals(10301, info.versionCode);

        JSONObject bad = new JSONObject(valid.toString()).put("sha256", "placeholder_sha256_hash_replace_with_real_hash");
        try { parse.invoke(um, bad); fail("placeholder sha must fail"); } catch (Exception expected) {}
        JSONObject http = new JSONObject(valid.toString()).put("apk_url", "http://example.com/MooMeadow-debug.apk");
        try { parse.invoke(um, http); fail("http URL must fail"); } catch (Exception expected) {}
    }

    @Test public void otaSheetsAndAllWidgetsRenderWithoutMissingViews() throws Exception {
        FarmGameView v = newView();
        touch(v, android.view.MotionEvent.ACTION_DOWN, 180, 300, 1, 1);
        UpdateManager.ReleaseInfo info = new UpdateManager.ReleaseInfo();
        info.versionCode = 10301; info.versionName = "1.3.1";
        info.changelogEn = "• Layered parallax opening with springy cow and bell glint\n• Smooth iOS/HyperOS-style pill drag and spring snap\n• x16 combo, persistence, widgets and OTA fixes";
        info.changelogTr = "• Katmanlı geçişli açılış, yaylı inek ve çan parıltısı\n• Akıcı yatay hap çubuğu sürükleme ve yay geri dönüşü\n• x16 kombo, kalıcılık, widget ve OTA düzeltmeleri";
        field(v, "otaOpen", true); field(v, "otaState", "available"); field(v, "otaInfo", info); field(v, "tr", true);
        drawTo(v, "ota_available_tr");

        field(v, "otaState", "error");
        field(v, "otaMessage", "Signature mismatch: this APK was signed with a different key than the installed app. Rebuild with the original key or uninstall once before installing.");
        drawTo(v, "ota_error");
        field(v, "otaOpen", false);
        call(v, "selectTabDirect", new Class<?>[]{int.class}, 2);
        field(v, "tr", true);
        drawTo(v, "levels_tr");

        FarmGameView tall = new FarmGameView(app);
        tall.layout(0, 0, 1080, 2400);
        field(tall, "introDone", true);
        field(tall, "introTime", 2.35f);
        call(tall, "selectTabDirect", new Class<?>[]{int.class}, 2);
        Bitmap tb = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888);
        tall.draw(new Canvas(tb));
        try (FileOutputStream fos = new FileOutputStream(new File(outDir, "levels_tall.png"))) { tb.compress(Bitmap.CompressFormat.PNG, 100, fos); }
        tb.recycle();
        tall.release();
        v.release();

        AppWidgetManager mgr = AppWidgetManager.getInstance(app);
        BaseCowWidgetProvider[] providers = {
                new BadgeWidget(), new ScoreMooWidget(), new FarmCardWidget(), new ComboStripWidget(),
                new BannerWidget(), new GardenPreviewWidget(), new StatsWidget(), new GlassStripWidget(),
                new DarkCardWidget(), new ResizableWidget()
        };
        Method build = BaseCowWidgetProvider.class.getDeclaredMethod("buildViews", Context.class, AppWidgetManager.class, int.class);
        build.setAccessible(true);
        int id = 100;
        for (BaseCowWidgetProvider p : providers) {
            android.widget.RemoteViews rv = (android.widget.RemoteViews) build.invoke(p, app, mgr, id++);
            FrameLayout host = new FrameLayout(app);
            android.view.View inflated = rv.apply(app, host);
            assertNotNull(inflated);
        }

        // Shared layout PendingIntents cannot overwrite one another's extras; direct rewards compose.
        android.content.Intent scoreTap = new android.content.Intent(app, ScoreMooWidget.class)
                .setAction(BaseCowWidgetProvider.ACTION_WIDGET_TAP).putExtra("amount", 3).putExtra("with_moo", false);
        new ScoreMooWidget().onReceive(app, scoreTap);
        long afterMoo = app.getSharedPreferences(GameData.PREFS, 0).getLong("score", 0);
        android.content.Intent plainTap = new android.content.Intent(app, GlassStripWidget.class)
                .setAction(BaseCowWidgetProvider.ACTION_WIDGET_TAP).putExtra("amount", 1).putExtra("with_moo", false);
        new GlassStripWidget().onReceive(app, plainTap);
        long afterPlain = app.getSharedPreferences(GameData.PREFS, 0).getLong("score", 0);
        assertTrue(afterPlain > afterMoo && afterMoo >= 3L);
    }

    @Test public void allEightMapsRenderAndQuickMapCycleWorks() throws Exception {
        assertEquals(8, GameData.THEME_COUNT);
        Paint paint = new Paint();
        Bitmap bmp = Bitmap.createBitmap(360, 640, Bitmap.Config.RGB_565);
        Canvas c = new Canvas(bmp);
        for (int t = 0; t < GameData.THEME_COUNT; t++) {
            assertFalse(GameData.themeName(t, true).isEmpty());
            assertFalse(GameData.themeName(t, false).isEmpty());
            PixelArt.drawBaseBackground(c, paint, 360, 640, t, t % 3, t % 2 == 0);
        }
        bmp.recycle();

        FarmGameView v = newView();
        touch(v, android.view.MotionEvent.ACTION_DOWN, 180, 300, 1, 1);
        assertEquals(0, (int) field(v, "theme"));
        call(v, "cycleFarmMap", new Class<?>[0]);
        assertEquals(1, (int) field(v, "theme"));
        call(v, "cycleFarmMap", new Class<?>[0]);
        assertEquals(2, (int) field(v, "theme"));
        call(v, "cycleFarmMap", new Class<?>[0]);
        // At LV1 only maps 0, 1, 2 are unlocked, so cycling wraps back to 0.
        assertEquals(0, (int) field(v, "theme"));
        v.release();
    }
}
