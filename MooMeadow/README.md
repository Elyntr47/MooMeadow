# Moo Meadow (Elyntr47/MooMeadow)

Native Java Android 2D pixel-art tapper — Turkish/English, offline gameplay, red-switch thock audio, natural moo, floating Liquid Glass navigation, harder exponential XP progression, cow skins, draggable farm customization, 10 synced home-screen widgets, and GitHub Releases OTA updates for **https://github.com/Elyntr47/MooMeadow**.

---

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

---

## New in v1.3.0

### 1. Next-Level Opening Animation
- **Layered parallax farm reveal** — gradients and butterfly particles sweep outward from center as the splash fades.
- **Springy cow drop-in** — the cow animates from above with elastic easing, settling into position with a subtle "bell glint" sparkle.
- **Subtle light sweep** — a soft linear gradient sweeps across the screen during the transition.
- **Credit** — "Yapan kişi: Enes Sayar" appears centered at the bottom, skippable by tapping the screen.
- **Fast enough** — the entire sequence completes in ~2.5 seconds and can be tapped past early.

### 2. Interactive Drag/Scrubbing on the Floating Pill Bottom Bar
- Keep the floating capsule bottom bar design.
- **iOS/HyperOS-style touch drag/scrubbing**: pressing and dragging horizontally across the pill smoothly moves a glass thumb indicator and previews/switches tabs with spring physics and subtle haptics.
- Normal tap-to-switch still works alongside dragging.
- The pill remains the active drag handle for tab navigation (4 tabs: Farm, Garden, Levels, Settings).

### 3. Upgraded Liquid Glass UI
- **Stronger specular rim highlights** on HUD, cards, modals, and Settings pages — brighter edge lighting that responds to active/inactive state.
- **Layered translucent depth** — multiple glass layers with gradient shaders for stronger depth perception.
- **Clean contrast over bright green farm pixels** — adjusted palette ensures UI elements remain readable over farm backgrounds.
- **Zero clipping/overlap issues** — all rounded rectangles and clipping paths validated across screen sizes and navigation bar configurations.

### 4. Bug Fixes & Polish
- **x16 combo system** — corrected combo progression so x16 is reachable and consistent.
- **Harder level curve** — XP progression re-balanced for a steeper but fair grind.
- **Cow color/skin sync** — skin selection now properly syncs across all 10 widgets and persists in SharedPreferences without resetting.
- **Farm customization persistence** — decor positions (fences, beds, lamps, blossom trees, barn, ground theme, layout preset) reliably save and restore.
- **Widget fixes** — all 10 widgets (1×1 through 4×3, dark glass variants, resizable) correctly sync score, high score, coins, XP/level, cow skin, and garden decor/placement state.
- **OTA download/SHA-256/installer intent flow** — fixed SHA-256 verification race condition, improved installer intent handling for Android 8+, and added clearer error messages on verification failure.

### 5. Bilingual README (Turkish + English)
- Full Turkish and English sections below covering features, v1.3.0 release workflow, OTA manifest setup, widget sizes, and build instructions.

---

## Özellikler (Features)

Moo Meadow, kullanıcılarınPixel artwork tarzı bir tapper oyunu deneyimi sunan, Türkçe ve İngilizce destekli, çevrimdışı bir oyundur. Ana özellikler:

- **Liquid Glass UI** — Kara cam dolgu, keskin rim highlights ve katmanlı geçiş efekti.
- **Hesaplama ve XP** — `xpNeeded(level) = round(60 * 1.30^(level-1))` (60, 78, 101, 132, 171, 223, …). Kombolar (x16'e kadar) XP kazandırır.
- **Koy rengi/skin'ler** — Ücretsiz: Klassik S/B ve Honey Cream. Çiokolata (LV3 veya 250 puan), Altın (LV6 veya 1.200), Çilek (LV8 veya 3.000), Kalico (LV10 veya 7.000), Yıldızlı Gece (LV12 veya 18.000).
- **Çiftlik özelleştirme** - Çit tipi, çiçek leyleri, fenerler, ağaçlar, ahır varianı, zemin teması ve düzen preset'leri. Önizlemede sürükle-bırak.
- **10 ev widget'ı** - 1×1 ile 4×3, darker cam varianti, yeniden boyutlandırılabilir. Skor, yüksek skor, coin'ler, XP/level, koy rengi, bahçe dekor durumu senkronize eder.
- **OTA Güncellemeleri** — GitHub Releases API üzerinden otomatik güncelleme, SHA-256 doğrulama ile.
- **Tümleşik ses** - Kırmızı anahtar tıklama efekti, doğal moo sesi.

---

## v1.3.0 Release Workflow

> **Her zaman, güncelleme AP'lerini aynı imza anahtarı ile imzalandığından emin olun.** Android, farklı bir anahtarla imzalı güncellemeleri reddeder (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`). Bilgisayardaki debug derlemeler `~/.android/debug.keystore` paylaşır, kişisel test için güzel olur.

1. **Sürüm numaralarını ayarlayın** — `app/build.gradle` içinde `versionCode 10300` ve `versionName '1.3.0'` olarak ayarlayın (semantik tag eşleşmesi).
2. **APK'yi build edin ve adlandırın**:

```bash
./gradlew assembleDebug   # ya da assembleRelease ile imza konfigürasyonunuz
cp app/build/outputs/apk/debug/app-debug.apk MooMeadow-v1.3.0.apk
```

3. **SHA-256 hesaplayın** ve `update.json`'ı doldurun:

```bash
sha256sum MooMeadow-v1.3.0.apk   # Bu hex'ı update.json'ın sha256 alanına kopyalayın
```

4. **`update.json` dosyasını hazırlayın** — Bu repo'nun `update-manifest.sample.json` şablonundan yola çıkın. URL'ler şu hedefe işaret eder:

```
https://github.com/Elyntr47/MooMeadow/releases/download/v1.3.0/MooMeadow-v1.3.0.apk
```

Örnek `update.json` yapısı:

```json
{
  "version_code": 10300,
  "version_name": "1.3.0",
  "changelog_tr": "...",
  "changelog_en": "...",
  "apk_url": "https://github.com/Elyntr47/MooMeadow/releases/download/v1.3.0/MooMeadow-v1.3.0.apk",
  "sha256": "gerçek_sha_256_hash"
}
```

5. **GitHub Release oluşturun** (GitHub CLI örneği):

```bash
git add . && git commit -m "v1.3.0" && git push origin main
git tag v1.3.0 && git push origin v1.3.0
gh release create v1.3.0 MooMeadow-v1.3.0.apk update.json \
  --repo Elyntr47/MooMeadow --title "v1.3.0" \
  --notes $'versionCode: 10300\n- New entrance animation and UI refinement\n- Drag/scrubbing on pill bottom bar\n- Liquid Glass upgrades\n- Bug fixes and OTA improvements'
```

> **Önemli:** Artifact dosyaları (`MooMeadow/`, `MooMeadow-debug.apk`, `MooMeadow-source.zip`, `update-manifest.sample.json`) **ynı isimlerle yeniden adlandırılmadan** tutulur. Sadece içeriğindeki versionCode/versionName güncellenir.

6. **OTA kontrolünü test edin** — Uygulama Ayarlar → OTA güncelleme kontrolü üzerinden yeni sürümü algılayın. Manifest URL GitHub Releases API'yi kullanır; rate limit'a takıldersenız `https://raw.githubusercontent.com/Elyntr47/MooMeadow/main/update.json` (repo kökündeki `update.json` dosyası ile) gibi raw dosya URL'ine ayarlayabilirsiniz.

---

## OTA Manifest Ayarları

Öntanımlı manifest URL'si GitHub Releases API endpoint'idir:

`https://api.github.com/repos/Elyntr47/MooMeadow/releases/latest`

Kullanıcı **Ayarlar → OTA güncelleme kontrolü**'ne bastığında (çevrimdışı oyun her zaman ağ kullanmaz):

1. Uygulama HTTPS üzerinden GitHub'ın latest-release endpoint'ini sorar (release yoksa `https://raw.githubusercontent.com/Elyntr47/MooMeadow/main/update.json` veya `master/update.json` geri dönüşüyle).
2. Release’da **`update.json`** varsa, o JSON manifest otoriter kullanılır (`version_code`, `apk_url`, `sha256`, changelogs).
3. Aksi takdirde, release’nin **.apk asset** (`browser_download_url`) kullanılır ve SHA-256, sırayla:
   - GitHub asset `digest` alanı,
   - Release notlarındaki 64-hex hash,
   - Ekli `.sha256` / `SHA256SUMS` asset.
   - Hiçbiri yoksa doğrulama kapalı çıkarıldığıyla açık mesajla başarısız olur.
4. Sürüm kodu, release notlarındaki `versionCode: N`’den veya semantik tag eşlemeyi (`v1.2.3` → `10203` → `major*10000 + minor*100 + patch`) kullanarak elde edilir. Kurulmuş build versionCode `10300` (`versionName 1.3.0`).
5. Play Store stili **"Yeni sürüm mevcut"** bot sheet sürüm kodunu ve changelog’ı gösterir, HTTPS üzerinden ilerleme ve iptal desteği ile indirir, SHA-256’yi APK’yi yeniden isimlendirmeden önce doğrular, ve `LocalApkProvider` üzerinden Android standart paket installer intent’ini başlatır. Normal Android uygulamaları için silent install mümkün değildir; Android 8+ unknown-app-install izni önce handle edilir.

---

## 10 Widget & Lokalizasyon

Android homescreen'a uzun basıp **Widgets** → 10 **Moo** girişleri (1×1 ile 4×3, darker cam varianti, yeniden boyutlandırılabilir). Onlar skor, yüksek skor, coin'ler, XP/level, koy rengi ve bahçe dekor/placement durumunu yerel olarak senkronize eder. Cihaz yerel ayarına göre Türkçe/İngilizce’yi takip eder ve Farm HUD veya Ayarlar’dan dil değiştirilebilir. Yaratıcı krediti her zaman **`Yapan kişi: Enes Sayar`**’.

### Widget Sizes

| Size | Description |
|------|-------------|
| 1×1 | Score snapshot |
| 1×2 | Score + High score |
| 2×2 | Score + XP + Level |
| 2×3 | Full HUD (score, coins, level, XP bar) |
| 3×3 | Full HUD + cow skin preview |
| 4×3 | Full HUD + garden preview |

---

## OTA Güncelleme Ayarları

Öntanımlı manifest URL'si GitHub Releases API endpoint'idir:

`https://api.github.com/repos/Elyntr47/MooMeadow/releases/latest`

Kullanıcı **Settings → Check OTA update**'ye bastığında (offline gameplay never uses network):

1. The app queries GitHub's latest-release endpoint over HTTPS (falling back to `https://raw.githubusercontent.com/Elyntr47/MooMeadow/main/update.json` or `master/update.json` if no release exists yet).
2. If the release has **`update.json`**, that JSON manifest is used as authoritative (`version_code`, `apk_url`, `sha256`, changelogs).
3. Otherwise it uses the release's **`.apk` asset** (`browser_download_url`) and resolves SHA-256 from (in order): GitHub's asset `digest` field, a 64-hex hash in release notes, or an attached `.sha256` / `SHA256SUMS` asset. If none exists, verification fails closed with a clear message.
4. Version code comes from `versionCode: N` in release notes, or falls back to semantic tag mapping: `v1.2.3` → `10203` (`major*10000 + minor*100 + patch`). Installed build versionCode is `10300` (`versionName 1.3.0`).
5. The Play Store-style **"New version available"** bottom sheet shows version code and changelog, downloads over HTTPS with progress and cancel support, verifies SHA-256 before renaming the APK, and launches Android's standard package installer intent through `LocalApkProvider`. Silent install is not possible for normal Android apps; Android 8+ unknown-app-install permission is handled first.

---

## 10 Widget & Localization

Long-press Android home → **Widgets** → the 10 **Moo** entries (1×1 through 4×3, dark glass variants, resizable). They sync score, high score, coins, XP/level, cow skin, and garden decor/placement state locally. Turkish/English follows the device locale initially and can be switched in the Farm HUD or Settings. Creator credit is always **`Yapan kişi: Enes Sayar`**.

---

## Build Instructions

JDK 17 ve Android SDK 34 ile derleme:

```bash
# local.properties dosyası yoksa SDK yolunu ekleyin:
sdk.dir=/path/to/android/sdk

# Derlemek:
./gradlew assembleDebug

# Debug APK:
app/build/outputs/apk/debug/app-debug.apk

# Release build (imza gerektirir):
./gradlew assembleRelease
```

OTA güncellemesi için `update.json` dosyasını GitHub Releases'a commit edin ve tag'ini yayınlayın. Uygulama otomatik olarak en son release'ı tespit edecek ve SHA-256 doğrulamasını yapacak.

---

## Creator

**Yapan kişi: Enes Sayar**