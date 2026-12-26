package com.meadow.moomeadow;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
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

    protected static final class ViewSpec {
        final int layoutRes, style;
        final boolean moo;
        ViewSpec(int layoutRes, int style, boolean moo) { this.layoutRes = layoutRes; this.style = style; this.moo = moo; }
    }

    final int layoutRes, style;
    final boolean dark, mooButton;

    BaseCowWidgetProvider(int layoutRes, int style, boolean dark, boolean mooButton) {
        this.layoutRes = layoutRes; this.style = style; this.dark = dark; this.mooButton = mooButton;
    }

    protected ViewSpec specFor(AppWidgetManager manager, int widgetId) {
        return new ViewSpec(layoutRes, style, mooButton);
    }

    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) manager.updateAppWidget(id, buildViews(context, manager, id));
    }

    @Override public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int widgetId, Bundle newOptions) {
        super.onAppWidgetOptionsChanged(context, manager, widgetId, newOptions);
        manager.updateAppWidget(widgetId, buildViews(context, manager, widgetId));
    }

    @Override public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (ACTION_WIDGET_TAP.equals(intent.getAction())) {
            SharedPreferences p = context.getSharedPreferences(GameData.PREFS, Context.MODE_PRIVATE);
            int amount = intent.getIntExtra("amount", mooButton ? 3 : 1);
            long pts = amount * GameRules.tapPower(p.getInt("power_level", 0), p.getInt("level", 1));
            GameData.addReward(p, pts, 2);
            if (intent.getBooleanExtra("with_moo", mooButton)) playWidgetMooAsync(this, context);
            pushAll(context);
            context.sendBroadcast(new Intent(ACTION_SCORE_SYNC).setPackage(context.getPackageName()));
        }
    }

    private static void playWidgetMooAsync(AppWidgetProvider provider, Context context) {
        final BroadcastPending pending = new BroadcastPending(provider.goAsync());
        try {
            MediaPlayer mp = MediaPlayer.create(context.getApplicationContext(), R.raw.moo);
            if (mp == null) { pending.finish(); return; }
            mp.setOnCompletionListener(m -> { try { m.release(); } catch (Exception ignored) {} pending.finish(); });
            mp.setOnErrorListener((m, what, extra) -> { try { m.release(); } catch (Exception ignored) {} pending.finish(); return true; });
            mp.start();
        } catch (Exception e) { pending.finish(); }
    }

    private static final class BroadcastPending {
        private final android.content.BroadcastReceiver.PendingResult result;
        private boolean done;
        BroadcastPending(android.content.BroadcastReceiver.PendingResult result) { this.result = result; }
        synchronized void finish() {
            if (done) return;
            done = true;
            try { result.finish(); } catch (Exception ignored) {}
        }
    }

    public static void pushAll(Context context) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        for (Class<?> cls : PROVIDERS) {
            try {
                BaseCowWidgetProvider p = (BaseCowWidgetProvider) cls.getDeclaredConstructor().newInstance();
                int[] ids = mgr.getAppWidgetIds(new ComponentName(context, cls));
                for (int id : ids) mgr.updateAppWidget(id, p.buildViews(context, mgr, id));
            } catch (Exception ignored) {}
        }
    }

    private RemoteViews buildViews(Context context, AppWidgetManager manager, int widgetId) {
        ViewSpec spec = specFor(manager, widgetId);
        SharedPreferences p = context.getSharedPreferences(GameData.PREFS, Context.MODE_PRIVATE);
        boolean tr = GameData.langTr(p);
        long score = p.getLong("score", 0L), best = Math.max(p.getLong("high_score", 0L), score);
        long coins = p.getLong("coins", 0L);
        int level = Math.max(1, p.getInt("level", 1)), xp = Math.max(0, p.getInt("xp", 0));
        int selectedSkin = Math.max(0, Math.min(GameData.SKIN_COUNT - 1, p.getInt("cow_skin", 0)));
        RemoteViews rv = new RemoteViews(context.getPackageName(), spec.layoutRes);
        int fg = dark ? 0xffffffff : 0xff3b2b1d, sub = dark ? 0xffcfe8d8 : 0xff6b5036;
        rv.setInt(R.id.widget_root, "setBackgroundResource", dark ? R.drawable.widget_bg_dark : R.drawable.widget_bg);
        rv.setImageViewBitmap(R.id.widget_cow, FarmDecor.renderCow(p));
        rv.setTextViewText(R.id.widget_score, spec.style == 1 ? compact(score) : (tr ? "Skor: " : "Score: ") + compact(score));
        rv.setTextViewText(R.id.widget_level, (tr ? "Seviye " : "Lv ") + level);
        rv.setTextViewText(R.id.widget_best, (tr ? "Rekor: " : "Best: ") + compact(best));
        String[] tNames = tr ? new String[]{"Çayır", "Sonbahar", "Bahar", "Kış"} : new String[]{"Meadow", "Autumn", "Spring", "Frost"};
        String themeLabel = tNames[Math.max(0, Math.min(3, p.getInt("theme", 0)))];
        String subText = spec.moo ? (tr ? "Mö! +3 • Lv " + level : "Moo! +3 • Lv " + level)
                : (spec.style == 4 ? (tr ? "Altın " : "Coins ") + compact(coins) + " • " + themeLabel : "Lv " + level + " • " + themeLabel);
        rv.setTextViewText(R.id.widget_sub, subText);
        int[][] colors = {{R.id.widget_score, fg}, {R.id.widget_level, sub}, {R.id.widget_best, dark ? 0xffffd86b : 0xff9c6c19}, {R.id.widget_sub, sub}};
        for (int[] c : colors) rv.setTextColor(c[0], c[1]);
        rv.setInt(R.id.widget_tap, "setBackgroundResource", dark ? R.drawable.widget_button_dark : R.drawable.widget_button);
        rv.setTextColor(R.id.widget_tap, dark ? 0xffffffff : 0xff2c2a20);
        rv.setTextViewText(R.id.widget_tap, spec.style == 1 ? (spec.moo ? "MÖ" : "+1") : (spec.moo ? (tr ? "MÖ! +3" : "MOO! +3") : (tr ? "DOKUN +1" : "TAP +1")));
        int needed = GameData.xpNeeded(level);
        rv.setProgressBar(R.id.widget_xp, needed, Math.min(xp, needed), false);

        vis(rv, R.id.widget_cow, spec.style != 3);
        vis(rv, R.id.widget_score, spec.style != 0);
        vis(rv, R.id.widget_sub, spec.style != 0);
        vis(rv, R.id.widget_level, spec.style == 4);
        vis(rv, R.id.widget_best, spec.style == 4);
        vis(rv, R.id.widget_xp, spec.style == 4);
        vis(rv, R.id.widget_preview, spec.style == 3);
        vis(rv, R.id.widget_tap, spec.style != 0);
        if (spec.style == 3) rv.setImageViewBitmap(R.id.widget_preview, renderPreview(p));

        Intent open = new Intent(context, MainActivity.class)
                .setAction("com.meadow.moomeadow.OPEN_FROM_WIDGET")
                .setData(Uri.parse("moomeadow://open/" + getClass().getSimpleName() + "/" + widgetId))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent openPi = PendingIntent.getActivity(context, widgetId, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        rv.setOnClickPendingIntent(R.id.widget_root, openPi);

        Intent tap = new Intent(context, getClass()).setAction(ACTION_WIDGET_TAP)
                .setData(Uri.parse("moomeadow://widget/" + getClass().getSimpleName() + "/" + widgetId));
        tap.putExtra("amount", spec.moo ? 3 : 1).putExtra("with_moo", spec.moo);
        PendingIntent tapPi = PendingIntent.getBroadcast(context, widgetId, tap, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        rv.setOnClickPendingIntent(R.id.widget_tap, tapPi);
        return rv;
    }

    private static String compact(long value) {
        if (value >= 1_000_000L) return (value / 100_000L) / 10f + "M";
        if (value >= 10_000L) return (value / 100L) / 10f + "K";
        return String.valueOf(value);
    }

    private static void vis(RemoteViews rv, int id, boolean show) {
        rv.setViewVisibility(id, show ? View.VISIBLE : View.GONE);
    }

    private static Bitmap cachedPreview;
    private static int cachedSig = -1;
    private static synchronized Bitmap renderPreview(SharedPreferences p) {
        int sig = 31 * (GameData.decorSignature(p) + FarmDecor.positionSignature(p)) + p.getInt("cow_skin", 0);
        if (cachedPreview != null && cachedSig == sig) return cachedPreview;
        Bitmap full = Bitmap.createBitmap(360, 640, Bitmap.Config.ARGB_8888);
        Paint paint = new Paint();
        paint.setAntiAlias(false);
        Canvas fc = new Canvas(full);
        PixelArt.drawBaseBackground(fc, paint, 360, 640, p.getInt("theme", 0), p.getInt("barn_variant", 0), p.getBoolean("decor_picket", false));
        FarmDecor.drawAll(fc, paint, p, 360, 640);
        Bitmap out = Bitmap.createBitmap(200, 100, Bitmap.Config.ARGB_8888);
        Canvas oc = new Canvas(out);
        oc.drawBitmap(full, new Rect(0, 70, 360, 265), new Rect(0, 0, 200, 100), paint);
        oc.drawBitmap(FarmDecor.renderCow(p), null, new Rect(68, 26, 132, 86), paint);
        full.recycle();
        cachedPreview = out;
        cachedSig = sig;
        return out;
    }
}
