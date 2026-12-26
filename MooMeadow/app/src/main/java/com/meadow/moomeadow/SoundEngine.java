package com.meadow.moomeadow;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import java.util.Random;

/** SoundPool playback of bundled red-switch thock variations and clear natural moo. */
final class SoundEngine {
    private final SoundPool pool;
    private final int[] thocks = new int[5];
    private final boolean[] loaded = new boolean[6];
    private int mooId;
    private final Random random = new Random();
    private int lastThock = -1;

    SoundEngine(Context context) {
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        pool = new SoundPool.Builder().setMaxStreams(6).setAudioAttributes(attrs).build();
        pool.setOnLoadCompleteListener((soundPool, sampleId, status) -> {
            if (status != 0) return;
            for (int i = 0; i < 5; i++) if (thocks[i] == sampleId) loaded[i] = true;
            if (mooId == sampleId) loaded[5] = true;
        });
        thocks[0] = pool.load(context, R.raw.thock_1, 1);
        thocks[1] = pool.load(context, R.raw.thock_2, 1);
        thocks[2] = pool.load(context, R.raw.thock_3, 1);
        thocks[3] = pool.load(context, R.raw.thock_4, 1);
        thocks[4] = pool.load(context, R.raw.thock_5, 1);
        mooId = pool.load(context, R.raw.moo, 1);
    }

    void playThock(boolean enabled, float volume) {
        if (!enabled) return;
        int idx = random.nextInt(5);
        if (idx == lastThock) idx = (idx + 1) % 5;
        lastThock = idx;
        if (loaded[idx]) {
            float vol = Math.max(0.05f, Math.min(1f, volume));
            pool.play(thocks[idx], vol, vol, 1, 0, 0.95f + random.nextFloat() * 0.10f);
        }
    }

    void playMoo() {
        if (loaded[5]) pool.play(mooId, 0.82f, 0.82f, 2, 0, 0.98f + random.nextFloat() * 0.04f);
    }

    void release() { pool.release(); }
}
