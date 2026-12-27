# MooMeadow v1.3.1

MooMeadow is a native Android pixel-art cow clicker written in Java, with Turkish/English localization, offline play, custom red-switch thock and moo audio, Liquid Glass surfaces, cow skins, draggable farm decor, 10 home-screen widgets, and SHA-256-verified OTA updates.

**Creator / Yapan kişi:** `Yapan kişi: Enes Sayar`

**Repository / Depo:** <https://github.com/Elyntr47/MooMeadow>

## Required artifact names (never rename)

- `MooMeadow/` — clean source project folder
- `MooMeadow-debug.apk` — installable debug APK (`versionCode 10301`, `versionName "1.3.1"`)
- `MooMeadow-source.zip` — source archive containing top-level `MooMeadow/`
- `update-manifest.sample.json` — ready-to-upload OTA JSON manifest

Do **not** rename release assets to `MooMeadow-v1.3.1.apk` or `app-release.apk`. Tag releases as **`v1.3.1`** while keeping these filenames unchanged. The debug variant intentionally uses package `com.meadow.moomeadow.debug`, but its internal `versionName` is exactly `1.3.1` (there is no `-debug` suffix).

---

# English

## Features

### v1.3.1 highlights

- **Frosted (buzlu) Liquid Glass UI:** 3-pass optical backdrop blur sampling behind every glass panel, capsule bar, HUD card and OTA modal, paired with a procedural `64×64` frosted ice-crystal grain `BitmapShader`, crisp top specular highlight, and frosted widget backgrounds.
- **Cuter plush cow (`PixelArt.drawCow`):** warm cocoa outlines, chubbier silhouette with cream belly shade, bouncy rounded floppy ears with pink inner flaps, baby horns, fluffy forehead tuft, symmetrical glossy eyes with double catchlights across all 7 skins, rosy cheeks, and happy `^ ^` tongue smile.
- **8 distinct maps + live biome ambience:** Meadow (`LV1`), Sunset Coast (`LV1`), Starry Night (`LV1`), Sakura Garden (`LV2`), Golden Autumn (`LV4`), Frost Valley (`LV6`), Lavender Hills (`LV8`), and Enchanted Glade (`LV10`), with a quick frosted **MAP / HARİTA** switcher on the farm screen and full 10-widget name sync.

### v1.3.0 highlights

- **Layered opening sequence (about 2.35 s):** expanding parallax farm reveal, two moving hill layers, springy emblem entrance, cow drop-in with gravity acceleration and damped bounce, brass-bell star glint, diagonal light sweep, and a crisp Liquid Glass credit pill reading `Yapan kişi: Enes Sayar`. Any first tap or Back press skips it cleanly **without** also triggering a farm click or adding score.
- **Interactive floating capsule bar:** four tabs (Farm, Garden, Levels, Settings). Press and drag horizontally to scrub the glass thumb continuously. A real damped spring (`update(dt)` physics) moves the thumb, tab previews follow segment crossings, soft tick haptics fire on tab crossings, and release snaps cleanly to the selected tab. Normal taps still switch immediately, and pointer IDs prevent a second finger from stealing the gesture.
- **Upgraded Liquid Glass UI:** native-resolution rendering for HUD, cards, sheets, controls, and the OTA modal; multi-stop translucent gradients, diagonal sheen, bright top specular lines, inner/outer rims, dark forest contrast layers over bright grass, and a uniform drawing/touch coordinate transform. The garden sheet fits four complete option cards initially, and toast messages use a dedicated lane above the capsule so they never cover list rows.
- **Combo and harder level curve:** `xpNeeded(level) = round(60 × 1.30^(level-1))` capped at 2,000,000 XP per level. The first requirements are **60, 78, 101, 132, 171, 223, 290, 376**. Consecutive taps inside a 0.95–1.30 s window (increasing slightly with level) build `mult = min(16, 1 + floor(streak / 3))`: streaks 1–2 give x1, streak 3 reaches x2, and streak 45 reaches **x16**. Multiplier XP bonus rises to +6 XP at high combo. Level-up and combo banners have separate timers and non-overlapping positions; rapid floating numbers coalesce instead of stacking into an unreadable block.
- **Cow skins and unlocks:** skin selection and the live farm cycler write to the same `cow_skin` preference, validate unlock state, and refresh all 10 widgets immediately.

| Skin | Unlock gate (level **or** best score) |
|---|---|
| Classic B&W / Honey Cream | Free (LV1) |
| Chocolate | LV3 or 250 points |
| Golden | LV6 or 1,200 points |
| Strawberry | LV8 or 3,000 points |
| Calico | LV10 or 7,000 points |
| Starry Night | LV12 or 18,000 points |

- **Farm customization persistence:** picket vs. rail fence, flower beds, lamps, blossom trees (LV3+), barn variants (Red/Teal at LV1, Blue at LV5), ground themes (Meadow LV1, Autumn LV6, Spring LV8, Frost LV10), draggable prop coordinates, and two placement presets persist in `SharedPreferences`. Resetting progress clears earned progress and farm layout while **preserving** language, sound, volume, moo cooldown, haptics, effects, and custom OTA URL settings.
- **Audio and haptics:** five procedural red-switch thock variations with a non-repeating picker, volume slider down to 0%, natural moo samples, ambient/milestone moo cooldown (3–20 s), explicit manual Mö button (1.8 s cooldown; still works when *auto* moo is muted), and separate subtle scrub-tick vs. tap haptics.

### Installation and signing note

Minimum Android version is **Android 6.0 (API 23)**. Install via file manager or ADB:

```bash
adb install -r MooMeadow-debug.apk
```

The debug package name is `com.meadow.moomeadow.debug`. Android allows an in-place/OTA update **only when the new APK has the same signing key as the installed APK**. The prebuilt APK in this delivery is signed with this build environment's debug key (certificate SHA-256 `31c96d9e89269e74542d1b3eed7010dcd98bbb3d503037af004917c3a3c673ea`), whereas the previously uploaded `v1.2.2`/`v1.3.0` APKs were signed with certificate SHA-256 `d0f1eed7c09c991ed96599bb94b28086c931a7320a1f72b678f01f8746cc2a65`.

- For **seamless OTA**, build on the machine (or with the `~/.android/debug.keystore`) that signed the installed app. Never commit a private keystore to a public repository.
- If the signer differs, `adb install -r` will be rejected by Android. Uninstalling the old debug package first works, but **uninstall wipes app data**. The in-app OTA preflight also detects signer mismatch before opening the installer and explains why.

## v1.3.1 release workflow (tag `v1.3.1`, exact filenames)

### 1. Build, verify, and package

Use JDK 17 and Android SDK 34. Run from the repository root (the folder containing `MooMeadow/`):

```bash
cd MooMeadow
export ANDROID_HOME=/path/to/android/sdk   # or create local.properties with sdk.dir=...
chmod +x gradlew
./gradlew clean assembleDebug testDebugUnitTest lintDebug
cd ..

cp MooMeadow/app/build/outputs/apk/debug/app-debug.apk MooMeadow-debug.apk

# Rebuild the clean source archive without caches, build outputs, or machine-local SDK paths.
rm -f MooMeadow-source.zip
zip -r MooMeadow-source.zip MooMeadow \
  -x 'MooMeadow/.gradle/*' 'MooMeadow/app/build/*' 'MooMeadow/local.properties' '*/.DS_Store'
```

The generated debug APK is `versionCode 10301`, `versionName 1.3.1`. Confirm with `aapt dump badging MooMeadow-debug.apk` and verify its signature with `apksigner verify --print-certs MooMeadow-debug.apk`.

### 2. Set the real SHA-256 and exact asset URL

Compute SHA-256 from the **final signed APK** and write it into `update-manifest.sample.json` **without renaming the file**:

```bash
SHA=$(sha256sum MooMeadow-debug.apk | awk '{print $1}')
python3 - "$SHA" <<'EOF_JSON'
import json, sys
from pathlib import Path
p = Path("update-manifest.sample.json")
data = json.loads(p.read_text(encoding="utf-8"))
data["version_code"] = 10301
data["version_name"] = "1.3.1"
data["apk_url"] = "https://github.com/Elyntr47/MooMeadow/releases/download/v1.3.1/MooMeadow-debug.apk"
data["sha256"] = sys.argv[1].lower()
out = json.dumps(data, ensure_ascii=False, indent=2) + "\n"
p.write_text(out, encoding="utf-8")
Path("MooMeadow/update.json").write_text(out, encoding="utf-8")
Path("update.json").write_text(out, encoding="utf-8")  # repo-root raw-manifest fallback
EOF_JSON
```

`MooMeadow/update.json` and the optional root `update.json` are repository metadata files for raw-manifest fallback; copying content to them does not rename any required deliverable.

### 3. Commit, tag, and publish with GitHub CLI

Install `gh` and authenticate first. For a tag that does not exist yet:

```bash
git add README.md update-manifest.sample.json update.json MooMeadow/
git commit -m "Release v1.3.1"
git push origin main

git tag -a v1.3.1 -m "MooMeadow v1.3.1"
git push origin v1.3.1

printf 'versionCode: 10301\n\nMooMeadow v1.3.1 — see release-attached manifest.\n' > /tmp/moo-release-notes.txt
gh release create v1.3.1 \
  MooMeadow-debug.apk \
  update-manifest.sample.json \
  MooMeadow-source.zip \
  --repo Elyntr47/MooMeadow \
  --title "v1.3.1" \
  --notes-file /tmp/moo-release-notes.txt
```

Upload `update-manifest.sample.json` with **that exact filename**. `UpdateManager` explicitly looks for `update.json` or `update-manifest.sample.json` among release assets and uses its `apk_url` and `sha256` fields as authoritative.

### Important: current GitHub state at delivery time

At the time these deliverables were prepared, GitHub already had tag `v1.3.0` and a release named `v1.3.0`, but its `MooMeadow-debug.apk` asset was actually an old **`versionCode 10202` / `1.2.2-debug`** binary, and the tag pointed to a preview commit with source bugs. Deliverables were not pushed automatically.

After committing the fixed source, update the existing release **without renaming files**:

```bash
gh release upload v1.3.0 \
  MooMeadow-debug.apk \
  update-manifest.sample.json \
  MooMeadow-source.zip \
  --repo Elyntr47/MooMeadow --clobber
```

If you also want tag `v1.3.0` to reference the corrected source commit, moving a public tag requires rewriting it (`git tag -f v1.3.0` and `git push --force origin refs/tags/v1.3.0`). Only do that deliberately after checking whether testers already fetched the old tag; replacing the release assets plus committing `MooMeadow/update.json` is enough for OTA content and SHA checks once all artifacts are signed consistently.

## OTA manifest setup and flow

### Manifest fields

```json
{
  "version_code": 10300,
  "version_name": "1.3.0",
  "apk_url": "https://github.com/Elyntr47/MooMeadow/releases/download/v1.3.0/MooMeadow-debug.apk",
  "sha256": "e99a99bbd421972fd62c0f2a7efbe1ef7d039192db22a9922f6ba164ed2906fa"
}
```

- `version_code`: integer compared against the installed package's version code. `10300` updates builds below 10300 (such as `10202` from v1.2.2); an installed `10300` build sees *Up to date*.
- `version_name`: display label (`"1.3.0"`).
- `apk_url`: must be **HTTPS** and point to the unchanged filename `MooMeadow-debug.apk`.
- `sha256`: exactly 64 hexadecimal characters. Placeholders fail during manifest parsing, before downloading. Cleartext HTTP URLs and redirects are rejected.
- `changelog_tr` / `changelog_en`: selected according to the active in-app language.

### Default lookup and verification pipeline

Default manifest URL in Settings is `https://api.github.com/repos/Elyntr47/MooMeadow/releases/latest`. You can override it in **Settings → Manifest URL** with another HTTPS GitHub release API URL or a direct HTTPS JSON manifest URL. A **Default** button restores the repository default.

1. Fetch over HTTPS with timeouts and redirect limits. GitHub Release API JSON is distinguished from a plain manifest.
2. If a release has a JSON asset, `update-manifest.sample.json` or `update.json` is preferred. For a manifest-less release, the app tries repository raw manifests (`MooMeadow/update.json`, then root `update.json`, then `master/update.json`) before using a bare APK asset; without a manifest it still requires a valid SHA-256 from GitHub's asset `digest`, a matching `.sha256`/`SHA256SUMS` entry, or release notes.
3. Downloads stream to `cache/update.apk.part` with progress and cancellation. New operations cancel older network operations cleanly, and callbacks cannot reopen a closed sheet.
4. SHA-256 is computed while streaming. Only a matching digest is promoted to `cache/update.apk`. Before `Install` becomes available, the updater verifies with `PackageManager` that:
   - the APK is parseable and its package name equals the running package (`com.meadow.moomeadow.debug` for debug OTA),
   - its internal `versionCode` equals manifest `version_code` and is newer than the installed build (this catches a `10300` release tag wrapping a `10202` APK),
   - its signing certificate matches at least one certificate of the installed app.
5. Tapping **Install** first handles Android 8+ *Install unknown apps* permission and automatically resumes the install handoff after returning from system settings. Immediately before launching `Intent.ACTION_VIEW`, the cached APK is SHA-256 re-checked. The intent uses `application/vnd.android.package-archive`, `FLAG_GRANT_READ_URI_PERMISSION`, `ClipData`, and the non-exported `LocalApkProvider` content URI (never a `file://` URI). Android's package installer still asks the user for confirmation; normal apps cannot silently install.

## Widget sizes and behavior

Add widgets by long-pressing the Android home screen → **Widgets** → Moo Meadow. There are 10 provider variants. Score, best score, level, XP bar, compact coin/theme summary (stats layout), cow skin, decor flags, themes, and custom prop positions come from the shared preference store.

| Provider label (layout) | Target cells | Default `minWidth × minHeight` (dp) | Resize mode | Contents / tap action |
|---|---:|---:|---|---|
| `Moo Cow 1x1` (Badge) | 1×1 | 40 × 40 | horizontal + vertical | Selected cow skin; tap opens app |
| `Moo Score + Mö 2x1` (ScoreMoo) | 2×1 | 110 × 50 | horizontal | Compact score, Lv/theme, **MÖ** button (+3 base, power-scaled, plays moo) |
| `Moo Farm Card 2x2` (FarmCard) | 2×2 | 110 × 110 | horizontal + vertical | Compact cow + score + theme row and full-width TAP button |
| `Moo Combo Strip 3x1` (ComboStrip) | 3×1 | 180 × 50 | horizontal | Strip layout with `+1` reward button |
| `Moo Meadow Banner 4x1` (Banner) | 4×1 | 250 × 50 | horizontal | Wide strip with score and `+1` button |
| `Moo Garden Preview 4x2` (GardenPreview) | 4×2 | 250 × 110 | horizontal + vertical | Rendered farm decor/cow preview plus score and TAP button |
| `Moo Stats Card 4x3` (Stats) | 4×3 | 250 × 180 | horizontal + vertical | Score, best, level, XP progress bar, coins/theme summary, TAP button |
| `Moo Glass Strip (Dark)` (GlassStrip) | 2×1 | 110 × 50 | horizontal | Dark glass strip with compact score and `+1` button |
| `Moo Dark Glass Card` (DarkCard) | 2×2 | 110 × 110 | horizontal + vertical | Dark compact card with score, theme and TAP button |
| `Moo Garden Resizable` (Resizable) | 3×2 default | 150 × 110 | horizontal + vertical | Adapts on resize: height `<85dp` → strip; width `<175dp` or height `<145dp` → card; width `≥235dp` → stats; otherwise garden preview |

Widget tap `PendingIntent`s include both the provider class and widget ID in their `Intent` data, so widgets that share `w_strip` or `w_card` layouts no longer overwrite each other's reward/moo extras. `ResizableWidget` receives `onAppWidgetOptionsChanged` and rebuilds its layout immediately. Compact layouts keep all visible views inside their minimum dimensions.

## Build and test instructions

Requirements:

- JDK **17**
- Android SDK Platform **34** and Build Tools **34**
- Gradle wrapper **8.7** and Android Gradle Plugin **8.5.2** (downloaded automatically)

Configuration:

- Set `ANDROID_HOME=/path/to/android/sdk`, or create `MooMeadow/local.properties` containing `sdk.dir=/path/to/android/sdk`. `local.properties` is intentionally excluded from source archives.
- `app/build.gradle` sets `compileSdk 34`, `minSdk 23`, `targetSdk 34`, `versionCode 10301`, and `versionName '1.3.1'`.
- The debug application ID suffix is `.debug`; release builds use `com.meadow.moomeadow`. OTA APK package verification expects the downloaded APK package to match the running package, so distribute debug-channel OTA through the debug APK (or build a properly signed matching release channel separately).

Commands (Linux/macOS; use `gradlew.bat` on Windows):

```bash
cd MooMeadow
./gradlew assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk

./gradlew testDebugUnitTest lintDebug
./gradlew assembleRelease   # requires your own release signing configuration for distribution
```

Automated tests cover exact XP curve values, x16 reachability/cap, SHA and semantic-version validation, intro skip without accidental score, auto intro completion, tap and continuous pill drag/spring settling, x16 gameplay and timeout, skin and prop persistence, all-position cache signatures, reset preserving user preferences, manifest rejection of placeholder SHA/HTTP URLs, OTA sheet rendering, all 10 widget layouts, and widget reward updates. Bundled WAV/PNG assets are already generated; `tools/generate_assets.py` (Python 3 + Pillow) is optional if you want to regenerate them.

---

# Türkçe

## Özellikler

### v1.3.1 yenilikleri

- **Buzlu (frosted) Liquid Glass arayüz:** Tüm cam kartlar, HUD, kapsül alt bar ve OTA penceresi arkasında 3 aşamalı bulanık kırılma, `64×64` buz kristali mikro-dokusu (`BitmapShader`), keskin üst yansıma çizgisi ve buzlu widget arka planları.
- **Daha tatlı inek çizimi (`PixelArt.drawCow`):** Sıcak kakao konturlar, tombul gövde ve krem karın gölgesi, yumuşak pembe içli kulaklar, küçük boynuzlar, alın perçemi, 7 deride simetrik parlak gözler, pembe yanaklar ve dilli gülümseme.
- **8 farklı harita ve canlı biyom efektleri:** Çayır (`LV1`), Gün Batımı Sahili (`LV1`), Yıldızlı Gece (`LV1`), Sakura Bahçesi (`LV2`), Altın Sonbahar (`LV4`), Buzlu Kış (`LV6`), Lavanta Yaylası (`LV8`), Büyülü Orman (`LV10`), çiftlik ekranında hızlı buzlu **HARİTA** butonu ve 10 widget uyumu.

### v1.3.0 yenilikleri

- **Katmanlı açılış animasyonu (yaklaşık 2,35 sn):** ortadan açılan paralaks çiftlik sahnesi, farklı hızlarda hareket eden iki tepe katmanı, yaylanan amblem kartı, yerçekimi ivmesi ve sönümlü zıplamayla inen inek, pirinç çan üzerinde yıldız parıltısı, çapraz ışık süpürmesi ve altında net şekilde `Yapan kişi: Enes Sayar` yazan Liquid Glass kredi kartı. İlk dokunuş veya Geri tuşu animasyonu **temiz biçimde atlatır**; aynı dokunuş yanlışlıkla çiftliğe puan kazandırmaz.
- **Etkileşimli yüzen kapsül çubuk:** dört sekme (Çiftlik, Bahçe, Seviye, Ayarlar). Parmağınızı yatay sürüklediğinizde cam başparmak göstergesi sürekli olarak parmağı izler. Sönümlü bir yay fiziği (`update(dt)`) göstergenin yerleşmesini sağlar, sekme önizlemeleri eşik geçişlerinde açılır, her sekme geçişinde hafif dokunsal titreşim verilir ve bırakınca seçili sekmeye yaylanarak oturur. Normal dokunuşla sekme değiştirme de korunur; ikinci parmak hareketi ilk sürüklemeyi devralamaz.
- **Geliştirilmiş Liquid Glass arayüz:** HUD, kartlar, alt sayfalar, kontroller ve OTA penceresi cihazın gerçek çözünürlüğünde çizilir. Katmanlı yarı saydam gradyanlar, çapraz parlama, parlak üst yansıma çizgileri, dış/iç çerçeve ışıkları ve parlak yeşil çim üzerinde okunaklılık sağlayan koyu orman tonları kullanılır. Çizim ve dokunma aynı koordinat dönüşümünü paylaşır. Bahçe sayfası ilk açılışta dört tam seçenek kartı gösterir; bildirim balonları alt çubuğun üstündeki ayrılmış boş şeritte durur, liste satırlarının üstünü kapatmaz.
- **Kombo ve daha dik seviye eğrisi:** `xpNeeded(level) = round(60 × 1.30^(level-1))` (seviye başına en fazla 2.000.000 XP). İlk seviye gereksinimleri **60, 78, 101, 132, 171, 223, 290, 376**. 0,95–1,30 sn arası (seviyeyle hafifçe artan) dokunuş penceresi içinde seri kurulur ve çarpan `min(16, 1 + floor(seri / 3))` olur: 1–2. dokunuş x1, 3. dokunuş x2, 45. dokunuş **x16** verir. Yüksek komboda XP kazancı +6'ya kadar çıkar. Seviye ve kombo afişleri ayrı zamanlayıcılara ve çakışmayan konumlara sahiptir; art arda gelen hızlı puan yazıları üst üste yığılmak yerine birleştirilir.
- **İnek derileri:** hem Stüdyo renk seçenekleri hem çiftlikteki hızlı RENK düğmesi aynı `cow_skin` tercihini yazar, kilit durumunu doğrular ve 10 widget'ı hemen günceller.

| Deri | Açılma koşulu (seviye **veya** en yüksek skor) |
|---|---|
| Klasik S/B / Bal Kreması | Ücretsiz (SV1) |
| Çikolata | SV3 veya 250 puan |
| Altın | SV6 veya 1.200 puan |
| Çilek | SV8 veya 3.000 puan |
| Calico | SV10 veya 7.000 puan |
| Yıldızlı Gece | SV12 veya 18.000 puan |

- **Çiftlik özelleştirme kalıcılığı:** beyaz çit/ahşap çit, çiçek tarhları, fenerler, çiçekli ağaçlar (SV3+), ahır renkleri (Kırmızı ve Turkuaz SV1, Mavi SV5), zemin temaları (Çayır SV1, Sonbahar SV6, Bahar SV8, Kış SV10), sürüklenen dekor koordinatları ve iki yerleşim ön ayarı `SharedPreferences` içinde saklanır. **İlerlemeyi sıfırla** skor/seviye/deri/dekor ilerlemesini sıfırlarken dil, ses, ses seviyesi, Mö bekleme süresi, titreşim, efekt ve özel OTA adresi ayarlarını **korur**.
- **Ses ve titreşim:** üst üste aynı örneği çalmayan beş kırmızı anahtar *thock* varyasyonu, %0'a kadar inen ses kaydırıcısı, doğal inek sesi, 3–20 sn ayarlanabilir otomatik Mö bekleme süresi, ayrı manuel Mö düğmesi (1,8 sn bekleme; *otomatik* Mö kapalıyken de çalar) ve sekme sürüklemesinde daha kısa dokunsal geri bildirim.

### Kurulum ve imza notu

En düşük sürüm **Android 6.0 (API 23)**'tür. Dosya yöneticisiyle veya ADB ile kurulur:

```bash
adb install -r MooMeadow-debug.apk
```

Debug paket adı `com.meadow.moomeadow.debug`'dir. Android, yerinde/OTA güncellemeye **yalnızca kurulu uygulamayla aynı imza anahtarına sahip APK'lar için** izin verir. Bu teslimattaki hazır APK bu derleme ortamının debug anahtarıyla imzalanmıştır (sertifika SHA-256: `31c96d9e89269e74542d1b3eed7010dcd98bbb3d503037af004917c3a3c673ea`); daha önce yüklenen `v1.2.2`/`v1.3.0` APK'ları ise `d0f1eed7c09c991ed96599bb94b28086c931a7320a1f72b678f01f8746cc2a65` sertifikasıyla imzalanmıştı.

- **Sorunsuz OTA** için kurulu uygulamayı imzalayan bilgisayarda (veya aynı `~/.android/debug.keystore` dosyasıyla) derleme yapın. Özel anahtar deposunu asla herkese açık depoya eklemeyin.
- Anahtar farklıysa Android `adb install -r` komutunu reddeder. Önce eski debug paketini kaldırmak çalışır, ancak **kaldırma uygulama verilerini siler**. Uygulama içi OTA ön kontrolü de imza farkını paket yükleyicisini açmadan yakalar ve nedeni gösterir.

## v1.3.0 sürüm iş akışı (`v1.3.0` etiketi, değişmeyen dosya adları)

### 1. Derleme, doğrulama ve paketleme

JDK 17 ve Android SDK 34 kullanın. Depo kökünde (`MooMeadow/` klasörünün bulunduğu yerde) çalıştırın:

```bash
cd MooMeadow
export ANDROID_HOME=/android/sdk/yolu   # veya local.properties içine sdk.dir=... yazın
chmod +x gradlew
./gradlew clean assembleDebug testDebugUnitTest lintDebug
cd ..

cp MooMeadow/app/build/outputs/apk/debug/app-debug.apk MooMeadow-debug.apk

rm -f MooMeadow-source.zip
zip -r MooMeadow-source.zip MooMeadow \
  -x 'MooMeadow/.gradle/*' 'MooMeadow/app/build/*' 'MooMeadow/local.properties' '*/.DS_Store'
```

Üretilen debug APK `versionCode 10300` ve `versionName 1.3.0` değerlerine sahiptir. `aapt dump badging MooMeadow-debug.apk` ve `apksigner verify --print-certs MooMeadow-debug.apk` ile doğrulayın.

### 2. Gerçek SHA-256 ve değişmeyen asset URL'si

SHA-256 değerini **son imzalı APK'dan** hesaplayın ve `update-manifest.sample.json` dosyasını **yeniden adlandırmadan** güncelleyin:

```bash
SHA=$(sha256sum MooMeadow-debug.apk | awk '{print $1}')
python3 - "$SHA" <<'EOF_JSON'
import json, sys
from pathlib import Path
p = Path("update-manifest.sample.json")
data = json.loads(p.read_text(encoding="utf-8"))
data["version_code"] = 10301
data["version_name"] = "1.3.1"
data["apk_url"] = "https://github.com/Elyntr47/MooMeadow/releases/download/v1.3.1/MooMeadow-debug.apk"
data["sha256"] = sys.argv[1].lower()
out = json.dumps(data, ensure_ascii=False, indent=2) + "\n"
p.write_text(out, encoding="utf-8")
Path("MooMeadow/update.json").write_text(out, encoding="utf-8")
Path("update.json").write_text(out, encoding="utf-8")
EOF_JSON
```

`MooMeadow/update.json` ve isteğe bağlı kök `update.json` dosyaları ham manifest yedeği için kullanılan depo meta verileridir; içerik kopyalamak zorunlu çıktı dosyalarının adını değiştirmez.

### 3. Commit, etiket ve GitHub Release yayını

Önce `gh` CLI'yi kurup oturum açın. Henüz bulunmayan bir etiket için:

```bash
git add README.md update-manifest.sample.json update.json MooMeadow/
git commit -m "Release v1.3.0"
git push origin main

git tag -a v1.3.0 -m "MooMeadow v1.3.0"
git push origin v1.3.0

printf 'versionCode: 10300\n\nMooMeadow v1.3.0 — ekli manifest dosyasına bakın.\n' > /tmp/moo-release-notes.txt
gh release create v1.3.0 \
  MooMeadow-debug.apk \
  update-manifest.sample.json \
  MooMeadow-source.zip \
  --repo Elyntr47/MooMeadow \
  --title "v1.3.1" \
  --notes-file /tmp/moo-release-notes.txt
```

`update-manifest.sample.json` dosyasını **tam bu adıyla** release'a yükleyin. Uygulama release içindeki `update.json` veya `update-manifest.sample.json` asset'ini öncelikli bulur ve `apk_url` ile `sha256` alanlarını esas alır.

### Önemli: teslim anındaki GitHub durumu

Bu paket hazırlanırken GitHub'da `v1.3.0` etiketi ve `v1.3.0` release'ı zaten vardı; ancak release'daki `MooMeadow-debug.apk` aslında eski **`versionCode 10202` / `1.2.2-debug`** dosyasıydı ve etiket derleme hatalı önizleme commit'ine işaret ediyordu. Uzak depoya otomatik push yapılmamıştır.

Kaynak kodu commit'ledikten sonra mevcut release'ı **dosya adlarını değiştirmeden** güncelleyin:

```bash
gh release upload v1.3.0 \
  MooMeadow-debug.apk \
  update-manifest.sample.json \
  MooMeadow-source.zip \
  --repo Elyntr47/MooMeadow --clobber
```

Etiket `v1.3.0`'ın da düzeltilmiş kaynak commit'ini göstermesi istenirse herkese açık etiket yeniden yazılmalıdır (`git tag -f v1.3.0` ve `git push --force origin refs/tags/v1.3.0`). Test kullanıcıları eski etiketi çekmiş olabileceğinden bunu yalnızca bilinçli olarak yapın. İmza anahtarı tutarlı olduğu sürece release asset'lerini değiştirip `MooMeadow/update.json` dosyasını commit'lemek OTA içeriği ve SHA kontrolü için yeterlidir.

## OTA manifest kurulumu ve akışı

### Manifest alanları

- `version_code`: kurulu paketin sürüm koduyla karşılaştırılan tamsayı. `10300`, daha eski build'leri (ör. v1.2.2'den `10202`) günceller; kurulu sürüm zaten `10300` ise *Güncel* gösterilir.
- `version_name`: arayüzde görünen sürüm adı (`"1.3.0"`).
- `apk_url`: **HTTPS** olmalı ve değişmeyen `MooMeadow-debug.apk` adına işaret etmelidir.
- `sha256`: tam 64 hex karakteri. Yer tutucu hash daha indirme başlamadan manifest aşamasında reddedilir. HTTP ve HTTPS dışına yönlendiren adresler engellenir.
- `changelog_tr` / `changelog_en`: uygulamanın aktif diline göre seçilir.

### Öntanımlı arama ve doğrulama sırası

Ayarlar'daki öntanımlı adres `https://api.github.com/repos/Elyntr47/MooMeadow/releases/latest` adresidir. **Ayarlar → Manifest adresi** satırından başka bir HTTPS GitHub release API adresi veya doğrudan HTTPS JSON manifest adresi girilebilir; **Varsayılan** düğmesi öntanımlıya döndürür.

1. Manifest zaman aşımı ve yönlendirme sınırıyla HTTPS üzerinden alınır. GitHub Release API yanıtı düz manifestten ayrılır.
2. Release'da JSON asset varsa `update-manifest.sample.json` veya `update.json` önceliklidir. JSON asset yoksa önce depo içindeki ham manifestler (`MooMeadow/update.json`, kök `update.json`, `master/update.json`) denenir. Bare APK kullanımında bile GitHub asset `digest`, eşleşen `.sha256`/`SHA256SUMS` satırı veya release notlarında geçerli SHA-256 aranır.
3. İndirme ilerleme ve iptal desteğiyle `cache/update.apk.part` dosyasına yazılır. Yeni istek eski ağ işlemini düzgün biçimde iptal eder; kapatılmış pencere geri çağrımlarla yeniden açılmaz.
4. SHA-256 indirme sırasında hesaplanır ve yalnızca eşleşen dosya `cache/update.apk` olarak taşınır. **Yükle** düğmesi etkinleşmeden önce `PackageManager` ile şunlar doğrulanır:
   - APK okunabilir ve paket adı çalışan uygulamayla aynıdır (debug OTA için `com.meadow.moomeadow.debug`),
   - APK'nın iç `versionCode` değeri manifestteki `version_code` ile eşit ve kurulu sürümden yüksektir (`10300` etiketli release içinde `10202` APK bulunması durumunu yakalar),
   - APK imza sertifikası kurulu uygulamanın sertifikalarından biriyle eşleşir.
5. **Yükle** önce Android 8+ *Bilinmeyen uygulamaları yükle* iznini kontrol eder; sistem ayarlarından geri dönüldüğünde kurulum devri otomatik sürdürülür. `Intent.ACTION_VIEW` açılmadan hemen önce önbellekteki APK'nın SHA-256'sı yeniden doğrulanır. Intent, `application/vnd.android.package-archive` türü, `FLAG_GRANT_READ_URI_PERMISSION`, `ClipData` ve dışa kapalı `LocalApkProvider` URI'sini kullanır (`file://` değil). Android paket yükleyicisi kullanıcı onayı sorar; normal uygulamalar sessiz kurulum yapamaz.

## Widget boyutları ve davranışı

Ana ekrana uzun basıp **Widget'lar** → Moo Meadow bölümünden eklenir. Toplam 10 sağlayıcı vardır. Skor, rekor, seviye, XP çubuğu, altın/tema özeti (istatistik düzeni), inek derisi, dekor durumları ve sürüklenmiş konumlar ortak tercih deposundan okunur.

| Widget etiketi (sağlayıcı) | Hedef hücre | Öntanımlı `minWidth × minHeight` (dp) | Boyutlandırma | İçerik / dokunma işlevi |
|---|---:|---:|---|---|
| `Moo Cow 1x1` (Badge) | 1×1 | 40 × 40 | yatay + dikey | Seçili inek derisi; dokununca uygulamayı açar |
| `Moo Score + Mö 2x1` (ScoreMoo) | 2×1 | 110 × 50 | yatay | Kısa skor, seviye/tema, **MÖ** düğmesi (+3 taban, güçle ölçeklenir, Mö çalar) |
| `Moo Farm Card 2x2` (FarmCard) | 2×2 | 110 × 110 | yatay + dikey | Kompakt inek + skor + tema satırı ve tam genişlik TAP düğmesi |
| `Moo Combo Strip 3x1` (ComboStrip) | 3×1 | 180 × 50 | yatay | `+1` ödüllü şerit düzeni |
| `Moo Meadow Banner 4x1` (Banner) | 4×1 | 250 × 50 | yatay | Geniş skor şeridi ve `+1` düğmesi |
| `Moo Garden Preview 4x2` (GardenPreview) | 4×2 | 250 × 110 | yatay + dikey | Çizilmiş dekor/inek önizlemesi, skor ve TAP düğmesi |
| `Moo Stats Card 4x3` (Stats) | 4×3 | 250 × 180 | yatay + dikey | Skor, rekor, seviye, XP çubuğu, altın/tema özeti ve TAP düğmesi |
| `Moo Glass Strip (Dark)` (GlassStrip) | 2×1 | 110 × 50 | yatay | Koyu cam şerit, kısa skor ve `+1` düğmesi |
| `Moo Dark Glass Card` (DarkCard) | 2×2 | 110 × 110 | yatay + dikey | Koyu kompakt kart, skor, tema ve TAP düğmesi |
| `Moo Garden Resizable` (Resizable) | Varsayılan 3×2 | 150 × 110 | yatay + dikey | Yeniden boyutlandırmada uyum sağlar: yükseklik `<85dp` → şerit; genişlik `<175dp` veya yükseklik `<145dp` → kart; genişlik `≥235dp` → istatistik; diğerleri → bahçe önizlemesi |

Widget dokunma `PendingIntent` URI'lerinde hem sağlayıcı sınıfı hem widget kimliği bulunur; aynı `w_strip` veya `w_card` düzenini kullanan widget'lar artık birbirlerinin ödül/Mö değerlerini ezmez. `ResizableWidget` boyut değişiminde yeni düzeni hemen kurar. Kompakt düzenler bütün görünür öğeleri minimum boyutların içinde tutar.

## Derleme ve test talimatları

Gereksinimler:

- **JDK 17**
- Android SDK Platform **34** ve Build Tools **34**
- Gradle wrapper **8.7** ve Android Gradle Plugin **8.5.2** (otomatik indirilir)

Yapılandırma:

- `ANDROID_HOME=/android/sdk/yolu` ortam değişkenini ayarlayın veya `MooMeadow/local.properties` içine `sdk.dir=/android/sdk/yolu` yazın. `local.properties` kaynak arşivine bilerek eklenmez.
- `app/build.gradle`: `compileSdk 34`, `minSdk 23`, `targetSdk 34`, `versionCode 10301`, `versionName '1.3.1'`.
- Debug paket son eki `.debug`'dir; release paket adı `com.meadow.moomeadow`'dur. OTA ön kontrolü APK paket adının çalışan uygulamayla aynı olmasını şart koşar; debug kanalı için debug APK'yı dağıtın.

Komutlar (Linux/macOS; Windows'ta `gradlew.bat` kullanın):

```bash
cd MooMeadow
./gradlew assembleDebug
# Çıktı: app/build/outputs/apk/debug/app-debug.apk

./gradlew testDebugUnitTest lintDebug
./gradlew assembleRelease   # dağıtım için kendi release imza yapılandırmanız gerekir
```

Otomatik testler XP eğrisi değerlerini, x16 erişimini ve sınırını, SHA/etiket doğrulamasını, skor kazandırmadan intro atlama ve intro'nun kendiliğinden bitmesini, normal dokunma ile kesintisiz hap sürükleme ve yay yerleşimini, oyun içi x16 ve zaman aşımını, deri/dekor kalıcılığını, tüm dekor konumlarının önbellek imzasını, kullanıcı ayarlarını koruyan sıfırlamayı, yer tutucu SHA ve HTTP URL retlerini, OTA pencerelerini, 10 widget düzeninin tamamını ve widget ödül güncellemelerini kapsar. WAV/PNG dosyaları projeye dahildir; isterseniz `tools/generate_assets.py` (Python 3 + Pillow) ile yeniden üretilebilir.

---

## Creator / Tasarım ve kod

**Yapan kişi: Enes Sayar**
