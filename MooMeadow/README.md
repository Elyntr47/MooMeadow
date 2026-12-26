# Moo Meadow (Elyntr47/MooMeadow)

Native Java Android 2D pixel-art tapper — Turkish/English, offline gameplay, red-switch thock audio, natural moo, floating Liquid Glass navigation, harder exponential XP progression, cow skins, draggable farm customization, 10 synced home-screen widgets, and GitHub Releases OTA updates for **https://github.com/Elyntr47/MooMeadow**.

## Install

Android 6.0 (API 23)+, package `com.meadow.moomeadow.debug` (debug variant):

```bash
adb install -r MooMeadow-debug.apk
# or open MooMeadow-debug.apk on the phone
```

Build from source with JDK 17 and Android SDK 34 (`local.properties` `sdk.dir=...` or `ANDROID_HOME`):

```bash
./gradlew assembleDebug
# app/build/outputs/apk/debug/app-debug.apk
```

## New in this build

- **Floating pill bottom navigation:** detached capsule (no edge-to-edge bar) with real blurred-farm backdrop, dark Liquid Glass fill, crisp specular rim, and 4 icon-only destinations with a mint active-icon highlight. Geometry reads `WindowInsets` navigation-bar height and adds a minimum 20dp-equivalent gap so it stays above gesture bars and 3-button navigation.
- **Harder XP grind:** `xpNeeded(level) = round(60 * 1.30^(level-1))` (60, 78, 101, 132, 171, 223, …). Taps give 1–5 XP depending on maintained combo (up to x16) rather than dumping huge XP from score, so high levels require sustained grinding and upgrades. Bell Power upgrade cost is also steeper.
- **Cow skins:** Classic B&W and Honey Cream are free. Chocolate (LV3 or 250 high score), Golden (LV6 or 1,200), Strawberry (LV8 or 3,000), Calico (LV10 or 7,000), and Starry Night (LV12 or 18,000). Change skin in **Garden Studio swatches** or via the meadow **SKIN / RENK** quick-cycle button. Skin selection persists and renders into all 10 home-screen widgets.
- **Garden & Cow Studio:** switch to Garden tab to see an unblurred live farm preview above a Liquid Glass studio sheet. Toggle fence style, flower beds, lamps, blossom trees, barn variants, ground themes; tap **Arrange preset** to switch layouts; or **drag flower beds, lamps, and blossom trees directly on the live preview** to place them. Positions persist in `SharedPreferences` and appear in the garden preview widget and main farm.
- Higher-level unlocks: LV3 blossom trees, LV5 Royal Blue barn, LV6 Autumn ground + Golden cow, LV8 Spring ground + Strawberry cow, LV10 Frost ground + Calico cow, LV12 Starry Night cow. Score thresholds offer an alternate grind route for special cow colors.

## OTA updates wired to `Elyntr47/MooMeadow`

Default manifest URL is the GitHub Releases API endpoint:

`https://api.github.com/repos/Elyntr47/MooMeadow/releases/latest`

When the user taps **Settings → Check OTA update** (offline gameplay never uses network):

1. The app queries GitHub's latest-release endpoint over HTTPS (falling back to `https://raw.githubusercontent.com/Elyntr47/MooMeadow/main/update.json` or `master/update.json` if no release exists yet).
2. If the release has **`update.json`**, that JSON manifest is used as authoritative (`version_code`, `apk_url`, `sha256`, changelogs).
3. Otherwise it uses the release's **`.apk` asset** (`browser_download_url`) and resolves SHA-256 from (in order): GitHub's asset `digest` field, a 64-hex hash in release notes, or an attached `.sha256` / `SHA256SUMS` asset. If none exists, verification fails closed with a clear message.
4. Version code comes from `versionCode: N` in release notes, or falls back to semantic tag mapping: `v1.2.3` → `10203` (`major*10000 + minor*100 + patch`). Installed build versionCode is `10202` (`versionName 1.2.2`).
5. The Play Store-style **“Yeni sürüm mevcut”** bottom sheet shows version code and changelog, downloads over HTTPS with progress and cancel support, verifies SHA-256 before renaming the APK, and launches Android's standard package installer intent through `LocalApkProvider`. Silent install is not possible for normal Android apps; Android 8+ unknown-app-install permission is handled first.

### How to publish a new release / tag

> **Always sign update APKs with the SAME signing key as the installed app.** Android rejects updates signed with a different key (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`). Debug builds produced on the same computer share `~/.android/debug.keystore`, which is fine for personal testing.

1. Set `versionCode 10203` and `versionName '1.2.3'` in `app/build.gradle` (match the semantic tag mapping).
2. Build and rename your APK to match the release URL filename:
   ```bash
   ./gradlew assembleDebug   # or assembleRelease with your release signing config
   cp app/build/outputs/apk/debug/app-debug.apk MooMeadow-v1.2.3.apk
   sha256sum MooMeadow-v1.2.3.apk   # copy this real hex into sha256
   ```
3. Create `update.json` from `update.json` / `update-manifest.sample.json` in this project. The URLs already target:
   `https://github.com/Elyntr47/MooMeadow/releases/download/v1.2.3/MooMeadow-v1.2.3.apk`
   Replace the sample `sha256` placeholder with the real APK hash. (The sample's hash is intentionally a placeholder and will not match a real APK until edited.)
4. Commit/tag and publish a GitHub Release (GitHub CLI example):
   ```bash
   git add . && git commit -m "v1.2.3" && git push origin main
   git tag v1.2.3 && git push origin v1.2.3
   gh release create v1.2.3 MooMeadow-v1.2.3.apk update.json \
     --repo Elyntr47/MooMeadow --title "v1.2.3" \
     --notes $'versionCode: 10203\n- New skins and garden features'
   ```
5. In the app, open **Settings → Check OTA update**. GitHub's unauthenticated Releases API allows ~60 requests/hour per IP; if you hit rate limits while testing repeatedly, set Manifest URL to the raw file URL `https://raw.githubusercontent.com/Elyntr47/MooMeadow/main/update.json` (commit `update.json` to the repo root too) to bypass the API. You can also attach `MooMeadow-v1.2.3.apk.sha256` instead of `update.json`, or rely on `versionCode: 10203` plus GitHub's asset digest. Keep the downloaded APK signed with the same key for subsequent OTA installs.

## 10 widgets & localization

Long-press Android home → **Widgets** → the 10 **Moo** entries (1×1 through 4×3, dark glass variants, resizable). They sync score, high score, coins, XP/level, cow skin, and garden decor/placement state locally. Turkish/English follows the device locale initially and can be switched in the Farm HUD or Settings. Creator credit is always **`Yapan kişi: Enes Sayar`**.
