package com.meadow.moomeadow;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.media.MediaPlayer;
import android.net.Uri;
import android.view.View;
import android.widget.RemoteViews;

/** Shared RemoteViews builder/updater for the 10 size and style variants. */
public abstract class BaseCowWidgetProvider extends AppWidgetProvider {
    public static final String ACTION_WIDGET_TAP = "com.meadow.moomeadow.WIDGET_TAP_V3";
    public static final String ACTION_SCORE_SYNC = "com.meadow.moomeadow.SCORE_SYNC_V3";
    static final Class<?>[] PROVIDERS = {
            BadgeWidget.class, ScoreMooWidget.class, FarmCardWidget.class, ComboStripWidget.class,
            BannerWidget.class, GardenPreviewWidget.class, StatsWidget.class, GlassStripWidget.class,
            DarkCardWidget.class, ResizableWidget.class
    };

    final int layoutRes, style; // style: 0 badge, 1 strip, 2 card, 3 garden preview, 4 stats
    final boolean dark, mooButton;
    BaseCowWidgetProvider(int layoutRes, int style, boolean dark, boolean mooButton) {
        this.layoutRes = layoutRes; this.style = style; this.dark = dark; this.mooButton = mooButton;
    }

    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) manager.updateAppWidget(id, buildViews(context));
    }

    @Override public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (ACTION_WIDGET_TAP.equals(intent.getAction())) {
            SharedPreferences p = context.getSharedPreferences(GameData.PREFS, Context.MODE_PRIVATE);
            int amount = intent.getIntExtra("amount", mooButton ? 3 : 1);
            long pts = amount * (1 + p.getInt("power_level", 0));
            GameData.addReward(p, pts);
            p.edit().putLong("widget_last_moo", System.currentTimeMillis()).apply();
            if (intent.getBooleanExtra("with_moo", mooButton)) playWidgetMooAsync(this, context);
            pushAll(context);
            context.sendBroadcast(new Intent(ACTION_SCORE_SYNC).setPackage(context.getPackageName()));
        }
    }

    private static void playWidgetMooAsync(AppWidgetProvider provider, Context context) {
        final android.content.BroadcastReceiver.PendingResult result = provider.goAsync();
        try {
            MediaPlayer mp = MediaPlayer.create(context.getApplicationContext(), R.raw.moo);
            if (mp == null) { result.finish(); return; }
            mp.setOnCompletionListener(m -> { try { m.release(); } catch (Exception ignored) {} result.finish(); });
            mp.setOnErrorListener((m, what, extra) -> { try { m.release(); } catch (Exception ignored) {} result.finish(); return true; });
            mp.start();
        } catch (Exception e) { result.finish(); }
    }

    public static void pushAll(Context context) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        for (Class<?> cls : PROVIDERS) {
            try {
                BaseCowWidgetProvider p = (BaseCowWidgetProvider) cls.getDeclaredConstructor().newInstance();
                int[] ids = mgr.getAppWidgetIds(new ComponentName(context, cls));
                if (ids.length == 0) continue;
                RemoteViews views = p.buildViews(context);
                mgr.updateAppWidget(ids, views);
            } catch (Exception ignored) { }
        }
    }

    private RemoteViews buildViews(Context context) {
        SharedPreferences p = context.getSharedPreferences(GameData.PREFS, Context.MODE_PRIVATE);
        boolean tr = GameData.langTr(p);
        long score = p.getLong("score", 0L), best = p.getLong("high_score", 0L);
        int level = p.getInt("level", 1), xp = p.getInt("xp", 0);
        RemoteViews rv = new RemoteViews(context.getPackageName(), layoutRes);
        int fg = dark ? 0xffffffff : 0xff3b2b1d, sub = dark ? 0xffcfe8d8 : 0xff6b5036;
        rv.setInt(R.id.widget_root, "setBackgroundResource", dark ? R.drawable.widget_bg_dark : R.drawable.widget_bg);
        rv.setImageViewBitmap(R.id.widget_cow, FarmDecor.renderCow(p));
        rv.setTextViewText(R.id.widget_score, (tr ? "Skor: " : "Score: ") + score);
        rv.setTextViewText(R.id.widget_level, (tr ? "Seviye " : "Lv ") + level);
        rv.setTextViewText(R.id.widget_best, (tr ? "Rekor: " : "Best: ") + best);
        String[] tNames = tr ? new String[]{"Çayır", "Sonbahar", "Bahar", "Kış Şafağı"} : new String[]{"Meadow", "Autumn", "Spring", "Frost"};
        String themeLabel = tNames[Math.max(0, Math.min(3, p.getInt("theme", 0)))];
        rv.setTextViewText(R.id.widget_sub, mooButton ? (tr ? "Mö! Birlikte böğür" : "Mö! Send a moo") : ("Lv " + level + " • " + themeLabel));
        int[][] colors = {{R.id.widget_score, fg}, {R.id.widget_level, sub}, {R.id.widget_best, 0xffe8bd58}, {R.id.widget_sub, sub}};
        for (int[] c : colors) rv.setTextColor(c[0], c[1]);
        rv.setInt(R.id.widget_tap, "setBackgroundResource", dark ? R.drawable.widget_button_dark : R.drawable.widget_button);
        rv.setTextColor(R.id.widget_tap, dark ? 0xffffffff : 0xff2c2a20);
        rv.setTextViewText(R.id.widget_tap, mooButton ? (tr ? "MÖ! +3" : "MOO! +3") : (tr ? "DOKUN +1" : "TAP +1"));
        rv.setProgressBar(R.id.widget_xp, GameData.xpNeeded(level), Math.min(xp, GameData.xpNeeded(level)), false);

        vis(rv, R.id.widget_cow, style != 3);
        vis(rv, R.id.widget_score, style != 0);
        vis(rv, R.id.widget_sub, style != 0);
        vis(rv, R.id.widget_level, style == 4);
        vis(rv, R.id.widget_best, style == 4);
        vis(rv, R.id.widget_xp, style == 4);
        vis(rv, R.id.widget_preview, style == 3);
        vis(rv, R.id.widget_tap, style != 0);
        if (style == 3) rv.setImageViewBitmap(R.id.widget_preview, renderPreview(context, p));

        Intent open = new Intent(context, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent openPi = PendingIntent.getActivity(context, 100 + layoutRes, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        rv.setOnClickPendingIntent(R.id.widget_cow, openPi);
        rv.setOnClickPendingIntent(R.id.widget_score, openPi);
        rv.setOnClickPendingIntent(R.id.widget_preview, openPi);

        Intent tap = new Intent(context, this.getClass()).setAction(ACTION_WIDGET_TAP).setData(Uri.parse("moomeadow://w/" + layoutRes));
        tap.putExtra("amount", mooButton ? 3 : 1).putExtra("with_moo", mooButton);
        PendingIntent tapPi = PendingIntent.getBroadcast(context, 200 + layoutRes, tap, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        rv.setOnClickPendingIntent(R.id.widget_tap, tapPi);
        return rv;
    }

    private static void vis(RemoteViews rv, int id, boolean show) { rv.setViewVisibility(id, show ? View.VISIBLE : View.GONE); }

    private static Bitmap cachedPreview;
    private static int cachedSig = -1;
    private static synchronized Bitmap renderPreview(Context context, SharedPreferences p) {
        int sig = GameData.decorSignature(p) + p.getInt("cow_skin", 0) * 10000000 + FarmDecor.positionSignature(p) * 100000;
        if (cachedPreview != null && cachedSig == sig) return cachedPreview;
        Bitmap full = Bitmap.createBitmap(360, 640, Bitmap.Config.RGB_565);
        Canvas fc = new Canvas(full); PaintHolder.paint.setAntiAlias(false);
        PixelArt.drawBaseBackground(fc, PaintHolder.paint, 360, 640, p.getInt("theme", 0), p.getInt("barn_variant", 0), p.getBoolean("decor_picket", false));
        FarmDecor.drawAll(fc, PaintHolder.paint, p, 360, 640);
        Bitmap out = Bitmap.createBitmap(200, 100, Bitmap.Config.ARGB_8888);
        Canvas oc = new Canvas(out);
        oc.drawBitmap(full, new Rect(0, 70, 360, 265), new Rect(0, 0, 200, 100), PaintHolder.paint);
        oc.drawBitmap(FarmDecor.renderCow(p), null, new Rect(70, 26, 134, 86), PaintHolder.paint);
        full.recycle();
        cachedPreview = out; cachedSig = sig;
        return out;
    }
    private static final class PaintHolder { static final android.graphics.Paint paint = new android.graphics.Paint(); }
}
