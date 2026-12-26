package com.meadow.moomeadow;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.Uri;
import android.os.Build;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/** GitHub Releases / HTTPS JSON OTA updater with verified APK download and package-installer handoff. */
final class UpdateManager {
    static final String GITHUB_REPO = "Elyntr47/MooMeadow";
    static final String DEFAULT_URL = "https://api.github.com/repos/" + GITHUB_REPO + "/releases/latest";
    static final String RAW_MAIN_URL = "https://raw.githubusercontent.com/" + GITHUB_REPO + "/main/update.json";
    static final String RAW_REPO_URL = "https://raw.githubusercontent.com/" + GITHUB_REPO + "/main/MooMeadow/update.json";
    static final String RAW_MASTER_URL = "https://raw.githubusercontent.com/" + GITHUB_REPO + "/master/update.json";
    private static final long MAX_APK_BYTES = 200L * 1024L * 1024L;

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
        boolean fromManifest;
    }

    private static final class Operation {
        volatile boolean cancelled;
        volatile HttpURLConnection connection;
    }

    private final AtomicReference<Operation> current = new AtomicReference<>();
    private volatile boolean released;

    void cancel() {
        Operation op = current.getAndSet(null);
        if (op != null) {
            op.cancelled = true;
            HttpURLConnection c = op.connection;
            if (c != null) c.disconnect();
        }
    }

    void release() { released = true; cancel(); }

    private Operation newOperation() {
        cancel();
        Operation op = new Operation();
        current.set(op);
        return op;
    }

    private boolean isActive(Operation op) {
        return !released && !op.cancelled && current.get() == op;
    }

    static int currentVersionCode(Context context) {
        try {
            PackageInfo p = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            return Build.VERSION.SDK_INT >= 28 ? (int) p.getLongVersionCode() : p.versionCode;
        } catch (Exception e) { return 0; }
    }

    void check(Context context, String manifestUrl, Listener listener) {
        final Context appContext = context.getApplicationContext();
        final Operation op = newOperation();
        listener.onChecking();
        String primary = (manifestUrl == null || manifestUrl.trim().isEmpty()) ? DEFAULT_URL : manifestUrl.trim();
        runAsync(() -> {
            ReleaseInfo info = null;
            String firstError = null;
            try { info = resolve(primary, op); } catch (Exception e) { firstError = messageOf(e); }
            if (isActive(op) && isDefaultRepoApi(primary) && (info == null || !info.fromManifest)) {
                // Prefer a committed JSON manifest over a bare APK fallback on a manifest-less release.
                String[] rawCandidates = {RAW_REPO_URL, RAW_MAIN_URL, RAW_MASTER_URL};
                for (String u : rawCandidates) {
                    if (!isActive(op)) break;
                    try {
                        ReleaseInfo rawInfo = resolve(u, op);
                        if (info == null || rawInfo.versionCode >= info.versionCode) info = rawInfo;
                        break;
                    } catch (Exception ignored) {}
                }
            }
            if (!isActive(op)) return;
            if (info == null) {
                postError(op, listener, firstError == null ? "No release or update.json found in Elyntr47/MooMeadow" : firstError);
                return;
            }
            final ReleaseInfo found = info;
            if (info.versionCode <= currentVersionCode(appContext)) {
                postError(op, listener, "UP_TO_DATE:" + info.versionName + " (" + info.versionCode + ")");
            } else {
                postIfActive(op, () -> listener.onFound(found));
            }
        });
    }

    private static boolean isDefaultRepoApi(String url) {
        return DEFAULT_URL.equals(url) || url.startsWith("https://api.github.com/repos/" + GITHUB_REPO);
    }

    private ReleaseInfo resolve(String url, Operation op) throws Exception {
        JSONObject root = fetchJson(url, op);
        if (root.has("tag_name") || root.has("assets")) return fromGithubRelease(root, op);
        return parseManifest(root);
    }

    private ReleaseInfo fromGithubRelease(JSONObject rel, Operation op) throws Exception {
        JSONArray assets = rel.optJSONArray("assets");
        JSONObject manifestAsset = findAsset(assets, "update.json");
        if (manifestAsset == null) manifestAsset = findAsset(assets, "update-manifest.sample.json");
        if (manifestAsset == null && assets != null) {
            for (int i = 0; i < assets.length(); i++) {
                JSONObject a = assets.getJSONObject(i);
                if (a.optString("name", "").toLowerCase(Locale.US).endsWith(".json")) { manifestAsset = a; break; }
            }
        }
        if (manifestAsset != null) {
            return parseManifest(fetchJson(manifestAsset.getString("browser_download_url"), op));
        }

        JSONObject apk = findAsset(assets, "MooMeadow-debug.apk");
        if (apk == null) {
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject a = assets.getJSONObject(i);
                    if (a.optString("name", "").toLowerCase(Locale.US).endsWith(".apk")) { apk = a; break; }
                }
            }
        }
        if (apk == null) throw new Exception("Latest GitHub release has no .apk asset yet");

        ReleaseInfo r = new ReleaseInfo();
        String tag = rel.optString("tag_name", "0.0.0");
        r.versionName = tag.replaceFirst("^[vV]", "");
        r.apkUrl = apk.getString("browser_download_url");
        requireHttps(r.apkUrl);
        String body = rel.optString("body", "");
        r.changelogTr = body.isEmpty() ? "GitHub Release " + tag : body;
        r.changelogEn = r.changelogTr;
        r.versionCode = extractVersionCode(body, semverToCode(tag));
        r.sha256 = cleanSha(apk.optString("digest", ""));
        if (r.sha256.isEmpty()) r.sha256 = shaFromMatchingLine(body, apk.optString("name", ""));

        JSONObject shaAsset = null;
        if (assets != null) {
            for (int i = 0; i < assets.length(); i++) {
                JSONObject a = assets.getJSONObject(i);
                String nl = a.optString("name", "").toLowerCase(Locale.US);
                if (nl.endsWith(".sha256") || nl.equals("sha256sums") || nl.equals("sha256sums.txt")) { shaAsset = a; break; }
            }
        }
        if (r.sha256.isEmpty() && shaAsset != null) {
            String txt = fetchText(shaAsset.getString("browser_download_url"), op);
            r.sha256 = shaFromMatchingLine(txt, apk.optString("name", ""));
            if (r.sha256.isEmpty() && txt.trim().matches("(?i)[0-9a-f]{64}")) r.sha256 = txt.trim().toLowerCase(Locale.US);
        }
        if (r.sha256.isEmpty()) r.sha256 = cleanSha(firstHexMatch(body));
        if (r.sha256.isEmpty()) {
            throw new Exception("No SHA-256 found. Attach update-manifest.sample.json, a .sha256 asset, or asset digest.");
        }
        return r;
    }

    private static JSONObject findAsset(JSONArray assets, String name) throws Exception {
        if (assets == null) return null;
        for (int i = 0; i < assets.length(); i++) {
            JSONObject a = assets.getJSONObject(i);
            if (name.equals(a.optString("name", ""))) return a;
        }
        return null;
    }

    private static String firstHexMatch(String text) {
        if (text == null) return "";
        Matcher m = Pattern.compile("(?<![0-9a-fA-F])([0-9a-fA-F]{64})(?![0-9a-fA-F])").matcher(text);
        return m.find() ? m.group(1) : "";
    }

    private static String shaFromMatchingLine(String text, String apkName) {
        if (text == null) return "";
        String[] lines = text.split("\\n");
        for (String line : lines) {
            if (!apkName.isEmpty() && line.contains(apkName)) {
                String hex = firstHexMatch(line);
                if (!hex.isEmpty()) return hex;
            }
        }
        String trimmed = text.trim();
        return trimmed.matches("(?i)[0-9a-f]{64}") ? trimmed.toLowerCase(Locale.US) : "";
    }

    static int semverToCode(String tag) {
        Matcher m = Pattern.compile("(\\d+)\\.(\\d+)(?:\\.(\\d+))?").matcher(tag);
        if (m.find()) {
            int maj = Integer.parseInt(m.group(1));
            int min = Integer.parseInt(m.group(2));
            int patch = m.group(3) != null ? Integer.parseInt(m.group(3)) : 0;
            return maj * 10000 + min * 100 + patch;
        }
        return 1;
    }

    private static int extractVersionCode(String text, int fallback) {
        if (text == null) return fallback;
        Matcher m = Pattern.compile("(?i)version[_\\s-]*code\\s*[:=#]?\\s*(\\d+)").matcher(text);
        if (m.find()) {
            try { return Integer.parseInt(m.group(1)); } catch (NumberFormatException ignored) {}
        }
        return fallback;
    }

    static String cleanSha(String raw) {
        if (raw == null) return "";
        String s = raw.trim().toLowerCase(Locale.US);
        if (s.startsWith("sha256:")) s = s.substring(7).trim();
        return s.matches("[0-9a-f]{64}") ? s : "";
    }

    private ReleaseInfo parseManifest(JSONObject o) throws Exception {
        ReleaseInfo r = new ReleaseInfo();
        r.versionCode = o.optInt("version_code", o.optInt("versionCode", -1));
        r.versionName = o.optString("version_name", o.optString("versionName", String.valueOf(r.versionCode)));
        r.changelogTr = o.optString("changelog_tr", o.optString("changelog", ""));
        r.changelogEn = o.optString("changelog_en", o.optString("changelog", ""));
        r.apkUrl = o.optString("apk_url", "").trim();
        r.sha256 = cleanSha(o.optString("sha256", ""));
        r.fromManifest = true;
        if (r.versionCode <= 0 || r.versionName.trim().isEmpty()) throw new Exception("Invalid manifest version fields");
        requireHttps(r.apkUrl);
        if (r.sha256.isEmpty()) throw new Exception("Manifest SHA-256 must be a 64-character hex digest");
        return r;
    }

    private static void requireHttps(String url) throws Exception {
        if (url == null || url.trim().isEmpty()) throw new Exception("Missing APK URL");
        URL u = new URL(url.trim());
        if (!"https".equalsIgnoreCase(u.getProtocol()) || u.getHost() == null || u.getHost().isEmpty()) {
            throw new Exception("Only HTTPS URLs are allowed");
        }
    }

    void download(Context context, ReleaseInfo info, Listener listener) {
        final Context appContext = context.getApplicationContext();
        final Operation op = newOperation();
        runAsync(() -> {
            File part = new File(appContext.getCacheDir(), "update.apk.part");
            File out = new File(appContext.getCacheDir(), "update.apk");
            HttpURLConnection conn = null;
            try {
                requireHttps(info.apkUrl);
                if (cleanSha(info.sha256).isEmpty()) throw new Exception("Manifest SHA-256 missing/invalid");
                if (part.exists() && !part.delete()) throw new Exception("Could not clear partial download");

                String currentUrl = info.apkUrl;
                for (int redirects = 0; redirects <= 6; redirects++) {
                    if (!isActive(op)) throw new Exception("Cancelled");
                    conn = open(currentUrl);
                    setConnection(op, conn);
                    int code = conn.getResponseCode();
                    if (code >= 300 && code < 400) {
                        String loc = conn.getHeaderField("Location");
                        conn.disconnect();
                        if (loc == null) throw new Exception("Redirect missing Location");
                        currentUrl = new URL(new URL(currentUrl), loc).toString();
                        requireHttps(currentUrl);
                        conn = null;
                        continue;
                    }
                    if (code != 200) throw new Exception("HTTP " + code);
                    break;
                }
                if (conn == null || conn.getResponseCode() != 200) throw new Exception("Too many redirects");

                long total = Build.VERSION.SDK_INT >= 24 ? conn.getContentLengthLong() : conn.getContentLength();
                if (total > MAX_APK_BYTES) throw new Exception("APK too large");
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                try (InputStream in = conn.getInputStream(); FileOutputStream fos = new FileOutputStream(part)) {
                    byte[] buf = new byte[16384];
                    long read = 0L;
                    int n, lastPct = -1;
                    while ((n = in.read(buf)) != -1) {
                        if (!isActive(op)) throw new Exception("Cancelled");
                        read += n;
                        if (read > MAX_APK_BYTES) throw new Exception("APK too large");
                        fos.write(buf, 0, n);
                        digest.update(buf, 0, n);
                        int pct = total > 0 ? (int) (read * 100L / total) : -1;
                        if (pct != lastPct) {
                            lastPct = pct;
                            final int fp = pct;
                            postIfActive(op, () -> listener.onProgress(fp));
                        }
                    }
                    fos.getFD().sync();
                } finally {
                    conn.disconnect();
                    clearConnection(op, conn);
                    conn = null;
                }

                String actual = hex(digest.digest());
                if (!info.sha256.equalsIgnoreCase(actual)) {
                    throw new Exception("SHA-256 mismatch (" + actual.substring(0, 12) + "…)");
                }
                if (!isActive(op)) throw new Exception("Cancelled");
                verifyApk(appContext, part, info.versionCode);
                out.delete();
                if (!part.renameTo(out)) throw new Exception("Could not finalize APK file");
                postIfActive(op, () -> { listener.onProgress(100); listener.onReady(); });
            } catch (Exception e) {
                if (part.exists()) part.delete();
                if (!isActive(op) || "Cancelled".equals(messageOf(e))) postError(op, listener, "Cancelled");
                else postError(op, listener, messageOf(e));
            } finally {
                if (conn != null) conn.disconnect();
                clearConnection(op, conn);
            }
        });
    }

    private static void verifyApk(Context context, File apk, int expectedVersionCode) throws Exception {
        PackageManager pm = context.getPackageManager();
        PackageInfo archive = pm.getPackageArchiveInfo(apk.getAbsolutePath(), 0);
        if (archive == null || archive.packageName == null) throw new Exception("Downloaded file is not a valid APK");
        if (!context.getPackageName().equals(archive.packageName)) {
            throw new Exception("APK package mismatch: " + archive.packageName);
        }
        long archiveCode = Build.VERSION.SDK_INT >= 28 ? archive.getLongVersionCode() : archive.versionCode;
        if (archiveCode != expectedVersionCode) {
            throw new Exception("APK versionCode " + archiveCode + " does not match manifest " + expectedVersionCode);
        }
        if (archiveCode <= currentVersionCode(context)) {
            throw new Exception("APK versionCode is not newer than the installed version");
        }

        int certFlags = Build.VERSION.SDK_INT >= 28 ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES;
        PackageInfo installed = pm.getPackageInfo(context.getPackageName(), certFlags);
        PackageInfo archiveSigned = pm.getPackageArchiveInfo(apk.getAbsolutePath(), certFlags);
        Set<String> installedCerts = signingCertHashes(installed);
        Set<String> archiveCerts = signingCertHashes(archiveSigned);
        if (archiveCerts.isEmpty()) throw new Exception("Downloaded APK has no signing certificate");
        boolean shared = false;
        for (String cert : archiveCerts) if (installedCerts.contains(cert)) { shared = true; break; }
        if (!shared) {
            throw new Exception("Signature mismatch: this APK was signed with a different key than the installed app. Rebuild with the original key or uninstall once before installing.");
        }
    }

    private static Set<String> signingCertHashes(PackageInfo info) throws Exception {
        Set<String> hashes = new HashSet<>();
        if (info == null) return hashes;
        Signature[] signatures;
        if (Build.VERSION.SDK_INT >= 28) {
            if (info.signingInfo == null) return hashes;
            signatures = info.signingInfo.hasMultipleSigners()
                    ? info.signingInfo.getApkContentsSigners() : info.signingInfo.getApkContentsSigners();
        } else {
            signatures = info.signatures;
        }
        if (signatures != null) {
            for (Signature sig : signatures) hashes.add(hex(MessageDigest.getInstance("SHA-256").digest(sig.toByteArray())));
        }
        return hashes;
    }

    static String sha256(File file) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new FileInputStream(file)) {
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) != -1) digest.update(buf, 0, n);
        }
        return hex(digest.digest());
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) sb.append(String.format(Locale.US, "%02x", b & 0xff));
        return sb.toString();
    }

    private interface Task { void run(); }
    private static void runAsync(final Task task) { new Thread(task::run, "moo-ota").start(); }
    private static void post(Runnable r) { new android.os.Handler(android.os.Looper.getMainLooper()).post(r); }

    private void postIfActive(Operation op, Runnable r) {
        post(() -> { if (isActive(op)) r.run(); });
    }
    private void postError(Operation op, Listener l, String msg) {
        postIfActive(op, () -> l.onError(msg));
    }
    private static void setConnection(Operation op, HttpURLConnection c) { op.connection = c; }
    private static void clearConnection(Operation op, HttpURLConnection c) {
        if (op.connection == c) op.connection = null;
    }
    private static String messageOf(Exception e) {
        return e.getMessage() == null || e.getMessage().trim().isEmpty() ? e.getClass().getSimpleName() : e.getMessage();
    }

    private static HttpURLConnection open(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(12000);
        c.setReadTimeout(20000);
        c.setInstanceFollowRedirects(false);
        c.setRequestProperty("User-Agent", "MooMeadow-Android-Updater/1.3.0");
        c.setRequestProperty("Accept", url.contains("api.github.com") ? "application/vnd.github+json" : "*/*");
        return c;
    }

    private String fetchText(String url, Operation op) throws Exception {
        requireHttps(url);
        String currentUrl = url;
        for (int redirects = 0; redirects <= 6; redirects++) {
            if (!isActive(op)) throw new Exception("Cancelled");
            HttpURLConnection c = open(currentUrl);
            setConnection(op, c);
            try {
                int code = c.getResponseCode();
                if (code >= 300 && code < 400) {
                    String loc = c.getHeaderField("Location");
                    if (loc == null) throw new Exception("Redirect missing Location");
                    currentUrl = new URL(new URL(currentUrl), loc).toString();
                    requireHttps(currentUrl);
                    continue;
                }
                if (code != 200) throw new Exception("HTTP " + code + " for manifest");
                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    int count = 0;
                    while ((line = br.readLine()) != null) {
                        count += line.length();
                        if (count > 2_000_000) throw new Exception("Manifest response too large");
                        sb.append(line).append('\n');
                    }
                }
                return sb.toString();
            } finally {
                c.disconnect();
                clearConnection(op, c);
            }
        }
        throw new Exception("Too many manifest redirects");
    }

    private JSONObject fetchJson(String url, Operation op) throws Exception {
        return new JSONObject(fetchText(url, op));
    }

    void install(Context context, String expectedSha256) {
        File apk = new File(context.getCacheDir(), "update.apk");
        if (!apk.exists() || !apk.isFile()) throw new IllegalStateException("Verified APK is no longer in cache; download it again.");
        try {
            if (expectedSha256 == null || !sha256(apk).equalsIgnoreCase(expectedSha256)) {
                throw new IllegalStateException("Cached APK failed SHA-256 re-check; download it again.");
            }
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Could not verify cached APK before install");
        }

        Uri uri = LocalApkProvider.apkUri(context);
        Intent intent = new Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.setClipData(ClipData.newRawUri("MooMeadow-debug.apk", uri));
        try {
            context.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            throw new IllegalStateException("No package installer app is available on this device");
        }
    }
}
