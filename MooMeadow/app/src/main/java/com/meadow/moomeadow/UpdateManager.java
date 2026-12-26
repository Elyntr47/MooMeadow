package com.meadow.moomeadow;

import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/** GitHub Releases / HTTPS JSON OTA updater with APK download, SHA-256 verification, and installer intent. */
final class UpdateManager {
    static final String GITHUB_REPO = "Elyntr47/MooMeadow";
    static final String DEFAULT_URL = "https://api.github.com/repos/" + GITHUB_REPO + "/releases/latest";
    static final String RAW_MAIN_URL = "https://raw.githubusercontent.com/" + GITHUB_REPO + "/main/update.json";
    static final String RAW_MASTER_URL = "https://raw.githubusercontent.com/" + GITHUB_REPO + "/master/update.json";

    interface Listener {
        void onChecking();
        void onFound(ReleaseInfo info);
        void onProgress(int percent);
        void onReady();
        void onError(String message);
    }

    static final class ReleaseInfo {
        int versionCode;
        String versionName, changelogTr, changelogEn, apkUrl, sha256;
    }

    private volatile boolean cancelled = false;
    private volatile HttpURLConnection activeConnection;

    void cancel() { cancelled = true; HttpURLConnection c = activeConnection; if (c != null) c.disconnect(); }

    static int currentVersionCode(Context context) {
        try {
            PackageInfo p = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            return android.os.Build.VERSION.SDK_INT >= 28 ? (int)p.getLongVersionCode() : p.versionCode;
        } catch (Exception e) { return 10202; }
    }

    void check(Context context, String manifestUrl, Listener listener) {
        cancelled = false;
        listener.onChecking();
        String primary = (manifestUrl == null || manifestUrl.trim().isEmpty()) ? DEFAULT_URL : manifestUrl.trim();
        runAsync(() -> {
            ReleaseInfo info = null; String firstError = null;
            try { info = resolve(primary); } catch (Exception e) { firstError = e.getMessage(); }
            if (info == null && (primary.equals(DEFAULT_URL) || primary.startsWith("https://api.github.com/repos/" + GITHUB_REPO))) {
                // Fallback if no GitHub Release exists yet but a raw update.json is committed to the repo.
                String[] rawCandidates = {RAW_MAIN_URL, RAW_MASTER_URL};
                for (String u : rawCandidates) {
                    try { info = resolve(u); break; } catch (Exception ignored) { }
                }
            }
            if (info == null) {
                postError(listener, firstError == null ? "No release or update.json found in Elyntr47/MooMeadow" : firstError);
                return;
            }
            final ReleaseInfo found = info;
            if (info.versionCode <= currentVersionCode(context)) {
                postError(listener, "UP_TO_DATE:" + info.versionName + " (" + info.versionCode + ")");
            } else post(() -> listener.onFound(found));
        });
    }

    private ReleaseInfo resolve(String url) throws Exception {
        JSONObject root = fetchJson(url, 0);
        if (root.has("tag_name") || root.has("assets")) return fromGithubRelease(root);
        return parseManifest(root);
    }

    private ReleaseInfo fromGithubRelease(JSONObject rel) throws Exception {
        JSONArray assets = rel.optJSONArray("assets");
        // Preferred: signed manifest JSON uploaded alongside the APK.
        if (assets != null) {
            JSONObject manifestAsset = null;
            for (int i = 0; i < assets.length(); i++) {
                JSONObject a = assets.getJSONObject(i); String n = a.optString("name", "").toLowerCase();
                if (n.equals("update.json")) { manifestAsset = a; break; }
                if (manifestAsset == null && n.endsWith(".json")) manifestAsset = a;
            }
            if (manifestAsset != null) return parseManifest(fetchJson(manifestAsset.getString("browser_download_url"), 1));
        }
        JSONObject apk = null, shaAsset = null;
        if (assets != null) {
            for (int i = 0; i < assets.length(); i++) {
                JSONObject a = assets.getJSONObject(i); String n = a.optString("name", "");
                if (n.toLowerCase().endsWith(".apk") && apk == null) apk = a;
                String nl = n.toLowerCase();
                if (nl.endsWith(".sha256") || nl.equals("sha256sums") || nl.equals("sha256sums.txt")) shaAsset = a;
            }
        }
        if (apk == null) throw new Exception("Latest GitHub release has no .apk asset yet");
        ReleaseInfo r = new ReleaseInfo();
        String tag = rel.optString("tag_name", "1.2.3");
        r.versionName = tag.replaceFirst("^[vV]", "");
        r.apkUrl = apk.getString("browser_download_url");
        String body = rel.optString("body", "");
        r.changelogTr = body.isEmpty() ? "GitHub Release " + tag : body;
        r.changelogEn = r.changelogTr;
        r.versionCode = extractInt(body, "versionCode", semverToCode(tag));
        r.sha256 = cleanSha(apk.optString("digest", "")); // GitHub asset digest (sha256:...)
        if (r.sha256.isEmpty()) {
            Matcher m = Pattern.compile("([0-9a-fA-F]{64})").matcher(body);
            if (m.find()) r.sha256 = m.group(1).toLowerCase();
        }
        if (r.sha256.isEmpty() && shaAsset != null) {
            String txt = fetchText(shaAsset.getString("browser_download_url"), 0);
            String apkName = apk.optString("name", "");
            for (String line : txt.split("\\n")) {
                if (line.contains(apkName) || shaAsset == null) {
                    Matcher m = Pattern.compile("([0-9a-fA-F]{64})").matcher(line);
                    if (m.find()) { r.sha256 = m.group(1).toLowerCase(); break; }
                }
            }
            if (r.sha256.isEmpty()) { Matcher m = Pattern.compile("([0-9a-fA-F]{64})").matcher(txt); if (m.find()) r.sha256 = m.group(1).toLowerCase(); }
        }
        if (r.sha256.isEmpty()) throw new Exception("No SHA-256 found. Add update.json, a .sha256 asset, asset digest, or sha256 in release notes.");
        return r;
    }

    private static int semverToCode(String tag) {
        Matcher m = Pattern.compile("(\\d+)\\.(\\d+)(?:\\.(\\d+))?").matcher(tag);
        if (m.find()) {
            int maj = Integer.parseInt(m.group(1)), min = Integer.parseInt(m.group(2)), patch = m.group(3) != null ? Integer.parseInt(m.group(3)) : 0;
            return maj * 10000 + min * 100 + patch;
        }
        Matcher only = Pattern.compile("(\\d+)").matcher(tag);
        return only.find() ? Integer.parseInt(only.group(1)) : 1;
    }
    private static int extractInt(String text, String key, int fallback) {
        Matcher m = Pattern.compile(key + "\\s*[:=#]?\\s*(\\d+)").matcher(text);
        return m.find() ? Integer.parseInt(m.group(1)) : fallback;
    }
    private static String cleanSha(String raw) {
        if (raw == null) return "";
        String s = raw.toLowerCase().replace("sha256:", "").replaceAll("[^0-9a-f]", "");
        return s.length() == 64 ? s : "";
    }

    private ReleaseInfo parseManifest(JSONObject o) throws Exception {
        ReleaseInfo r = new ReleaseInfo();
        r.versionCode = o.optInt("version_code", o.optInt("versionCode", -1));
        r.versionName = o.optString("version_name", o.optString("versionName", String.valueOf(r.versionCode)));
        r.changelogTr = o.optString("changelog_tr", o.optString("changelog", ""));
        r.changelogEn = o.optString("changelog_en", o.optString("changelog", ""));
        r.apkUrl = o.optString("apk_url", "");
        r.sha256 = cleanSha(o.optString("sha256", ""));
        if (r.versionCode <= 0 || r.apkUrl.isEmpty()) throw new Exception("Invalid manifest fields");
        return r;
    }

    void download(Context context, ReleaseInfo info, Listener listener) {
        cancelled = false;
        runAsync(() -> {
            HttpURLConnection conn = null;
            File part = new File(context.getCacheDir(), "update.apk.part");
            File out = new File(context.getCacheDir(), "update.apk");
            try {
                if (!info.apkUrl.startsWith("https://")) throw new Exception("APK URL must use HTTPS");
                String current = info.apkUrl;
                boolean ok200 = false;
                for (int redirects = 0; redirects < 6; redirects++) {
                    conn = open(current); activeConnection = conn;
                    int code = conn.getResponseCode();
                    if (code >= 300 && code < 400) {
                        String loc = conn.getHeaderField("Location"); conn.disconnect();
                        current = new URL(new URL(current), loc).toString();
                        if (!current.startsWith("https://")) throw new Exception("Insecure redirect blocked");
                        continue;
                    }
                    if (code != 200) throw new Exception("HTTP " + code);
                    ok200 = true; break;
                }
                if (!ok200 || conn == null) throw new Exception("Too many redirects");
                long total = conn.getContentLengthLong();
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                try (InputStream in = conn.getInputStream(); FileOutputStream fos = new FileOutputStream(part)) {
                    byte[] buf = new byte[16384]; long read = 0; int n, lastPct = -1;
                    while ((n = in.read(buf)) != -1) {
                        if (cancelled) throw new Exception("Cancelled");
                        read += n;
                        if (total > 200L*1024*1024 || read > 200L*1024*1024) throw new Exception("APK too large");
                        fos.write(buf, 0, n); digest.update(buf, 0, n);
                        int pct = total > 0 ? (int)(read * 100L / total) : -1;
                        if (pct != lastPct) { lastPct = pct; final int fp = pct; post(() -> listener.onProgress(fp)); }
                    }
                } finally { conn.disconnect(); activeConnection = null; }
                StringBuilder hex = new StringBuilder();
                for (byte b : digest.digest()) hex.append(String.format("%02x", b));
                if (info.sha256 == null || info.sha256.length() != 64) throw new Exception("Manifest SHA-256 missing/invalid");
                if (!info.sha256.equalsIgnoreCase(hex.toString())) throw new Exception("SHA-256 mismatch (" + hex.toString().substring(0, 10) + "…)");
                if (out.exists()) out.delete();
                if (!part.renameTo(out)) throw new Exception("Could not finalize APK file");
                post(() -> listener.onProgress(100)); post(() -> listener.onReady());
            } catch (Exception e) {
                if (part.exists()) part.delete();
                postError(listener, cancelled ? "Cancelled" : (e.getMessage() == null ? "Download failed" : e.getMessage()));
            }
        });
    }

    private interface Task { void run() throws Exception; }
    private static void runAsync(final Task task) { new Thread(() -> { try { task.run(); } catch (Exception ignored) {} }, "moo-ota").start(); }
    private static void post(Runnable r) { new android.os.Handler(android.os.Looper.getMainLooper()).post(r); }
    private static void postError(Listener l, String msg) { post(() -> l.onError(msg)); }

    private static HttpURLConnection open(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10000); c.setReadTimeout(20000); c.setInstanceFollowRedirects(false);
        c.setRequestProperty("User-Agent", "MooMeadow-Android-Updater");
        c.setRequestProperty("Accept", "application/vnd.github+json, application/json, text/plain, */*");
        return c;
    }

    private String fetchText(String url, int depth) throws Exception {
        if (depth > 2) throw new Exception("Redirect depth exceeded");
        if (!url.startsWith("https://")) throw new Exception("Only HTTPS URLs are allowed");
        String current = url;
        for (int r = 0; r < 6; r++) {
            HttpURLConnection c = open(current); activeConnection = c;
            int code = c.getResponseCode();
            if (code >= 300 && code < 400) {
                String loc = c.getHeaderField("Location"); c.disconnect();
                current = new URL(new URL(current), loc).toString();
                if (!current.startsWith("https://")) throw new Exception("Insecure redirect");
                continue;
            }
            if (code != 200) { c.disconnect(); throw new Exception("HTTP " + code); }
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
                String line; int count = 0;
                while ((line = br.readLine()) != null) { count += line.length(); if (count > 2_000_000) throw new Exception("Response too large"); sb.append(line).append('\n'); }
            } finally { c.disconnect(); activeConnection = null; }
            return sb.toString();
        }
        throw new Exception("Too many redirects");
    }
    private JSONObject fetchJson(String url, int depth) throws Exception { return new JSONObject(fetchText(url, depth)); }

    void install(Context context) {
        Uri uri = LocalApkProvider.apkUri(context);
        Intent intent = new Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.setClipData(ClipData.newRawUri("MooMeadow APK", uri));
        context.startActivity(intent);
    }
}
