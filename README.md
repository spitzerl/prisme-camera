<div align="center">
  <img src="docs/icon.png" alt="Prisme icon" width="96" height="96">

  <h1>Prisme</h1>

  <p><strong>Photos without traces.</strong><br>
  A privacy-first Android camera for all smartphones,<br>
  with a deliberately simple Material 3 Expressive interface.</p>

  <p>
    <a href="https://github.com/spitzerl/prisme-camera/releases/latest"><img src="https://img.shields.io/github/v/release/spitzerl/prisme-camera?style=flat-square&amp;label=release&amp;color=2ea44f" alt="Latest release"></a>
    <img src="https://img.shields.io/badge/Android-13%2B-3DDC84?style=flat-square&amp;logo=android&amp;logoColor=white" alt="Android 13+">
    <a href="LICENSE"><img src="https://img.shields.io/github/license/spitzerl/prisme-camera?style=flat-square" alt="License"></a>
    <img src="https://img.shields.io/badge/network-none-111111?style=flat-square&amp;logo=wifi&amp;logoColor=white" alt="No network permission">
  </p>

  <p>
    <a href="https://github.com/spitzerl/prisme-camera/releases/latest">
      <img src="https://img.shields.io/badge/Download-Latest%20APK-2EA44F?style=for-the-badge&amp;logo=android&amp;logoColor=white" alt="Download latest APK">
    </a>
    <a href="https://fdroid.link/#https://spitzerl.github.io/prisme-camera/fdroid/repo?fingerprint=E57D19225284F41F1B5011D639A43CFA0ADC28D96D5DF5573713A4720229468B">
      <img src="https://img.shields.io/badge/Add%20to-F--Droid-1976D2?style=for-the-badge&amp;logo=fdroid&amp;logoColor=white" alt="Add to F-Droid">
    </a>
  </p>

  <p>
    <sub>
      F-Droid opens the add-repository prompt.
      For another store, copy an install link below.
    </sub>
  </p>
</div>

<details>
<summary><strong>Copy install links for another app store</strong></summary>

**Latest GitHub release / APK**

```text
https://github.com/spitzerl/prisme-camera/releases/latest
```

**Orion Store (Orbit) / Obtainium — GitHub repository**

```text
https://github.com/spitzerl/prisme-camera
```

**F-Droid / Droid-ify / Neo Store — repository URL**

```text
https://spitzerl.github.io/prisme-camera/fdroid/repo
```

**F-Droid repository fingerprint**

```text
E57D19225284F41F1B5011D639A43CFA0ADC28D96D5DF5573713A4720229468B
```

</details>

> **Status: v0.3.8.** Simplified interface: no filters or editing studio, a viewfinder framed in 4:3 / 1:1 / 16:9, a precision zoom dial and a gallery for the configured photo folder with retouch, metadata, sharing and deletion. Advanced computational features (multi-frame HDR, computational night mode, RAW, 50 MP, portrait, 4K60) remain planned. See [roadmap](#roadmap) and [`docs/PARITY.md`](docs/PARITY.md). Screenshots of the current interface are in [`docs/screenshots`](docs/screenshots).

## What Prisme does

| Area | Available in v0.3.8 | Known limitations |
|---|---|---|
| **Photo** | CameraX capture, tap-to-focus that keeps metering on the tapped point in continuous AF, automatic macro lens recovery, auto/on/off flash, screen flash on the front camera, 3 s / 10 s timer, grid, front/back switch, optional selfie mirroring | No multi-frame HDR, no computational Night Sight, no RAW/DNG, no 50 MP, no portrait mode |
| **Format** | 4:3, 1:1 and 16:9, selectable from the viewfinder header or settings. 4:3 and 1:1 are shown between black bars; photos are cropped to the chosen ratio (1:1 is center-cropped) | 16:9 lets controls overlay the bottom of the viewfinder over a legibility gradient |
| **Zoom** | 0.5× / 1× / 2× / 5× presets depending on the exposed range, pinch-to-zoom on the viewfinder. **Long-press a preset and drag horizontally**: a half-circle dial appears for precise logarithmic zoom adjustment (scroll direction is inverted relative to finger travel) | Above 2×, zoom is digital without computational zoom |
| **Gallery** | The bottom-left thumbnail opens a full-screen gallery of every image in the configured folder: date sections, thumbnail grid, swipeable viewer, pinch/double-tap zoom, retouch (rotate, mirror, crop, brightness/contrast/saturation), EXIF editing/removal, share and delete | Without `READ_MEDIA_IMAGES`, Android only exposes photos created by Prisme; photos from other apps need media access or a SAF folder selection. Edited copies are re-encoded (metadata kept only on request). Videos are not listed |
| **Video** | Full HD or 4K recording depending on the lens, with or without audio, recording timer, stop button or Back | No 4K60, no slow motion, no HDR video, no video metadata scrubbing |
| **Stabilization** | Electronic stabilization is only active in Video mode; optical stabilization follows the app setting | Preview stabilization is intentionally disabled in photo mode to keep zoom and pan responsive |
| **Privacy** | **Strict** mode by default (photo re-encoded without EXIF/GPS/XMP), opt-in **Expert** mode, **Expert + position** opt-in with permission; viewfinder privacy button cycles the three choices, long press opens the matching privacy settings; no network permission | Videos keep container metadata; in Expert mode, 1:1 crops are re-encoded and lose EXIF |
| **Interface** | Material 3 Expressive, Material You dynamic colors, light/dark/system theme, Manrope, customizable quick-access bar: user-chosen and reorderable buttons for photo and video modes, including an optional stabilization toggle (off the bar by default), configured from **Settings → Quick-access bar**; **Full HD / 4K** toggle in Video mode, `Photo · Video` modes; English by default with French when the system language is French; app name always Prisme | Portrait orientation locked |
| **Storage** | MediaStore: `DCIM/Camera` for photos and videos. No broad storage permission | Files remain readable by other apps with media access |
| **Devices** | Works on **Android 13 and newer** (API 33 minimum) across smartphones. CameraX uses the logical camera and adapts to the lenses exposed by the device; see [`docs/COMPATIBILITY.md`](docs/COMPATIBILITY.md) for device-specific notes | Image output, video quality, zoom ranges, macro switching and stabilization depend on hardware and vendor HAL |

### What Prisme does not try to do

- **No proprietary camera-app clone.** Google/cloud features (Add Me, Best Take, Magic Editor, Video Boost, Zoom Enhance, Frequent Faces, Lens, cloud backup) are out of scope.
- **No computational zoom.** 0.5× / 1× / 2× presets rely on the lenses exposed by the device; beyond that, zoom is digital and no equivalent computational-zoom quality is claimed. Device-specific zoom behavior is documented in [`docs/COMPATIBILITY.md`](docs/COMPATIBILITY.md).
- **No system camera takeover.** On Android 11+, media capture intents and the lock-screen camera shortcut are reserved to pre-installed system camera apps; a third-party APK cannot claim them. **Settings → App → Default camera app** requests a camera role if the device exposes one, otherwise opens the system Default apps screen with an explanation.
- **No network.** The app declares neither `INTERNET` nor `ACCESS_NETWORK_STATE` (explicitly removed from the merged manifest).

## Privacy

Prisme follows a local-first policy, documented in detail in [`docs/PRIVACY.md`](docs/PRIVACY.md).

### Permissions

| Permission | When it is requested | Purpose |
|---|---|---|
| `CAMERA` | On the home screen, when the user taps “Allow camera” | Viewfinder, photos, videos |
| `RECORD_AUDIO` | When switching to Video mode with audio enabled, or on the first recording with audio | Video sound only |
| `READ_MEDIA_IMAGES` / `READ_MEDIA_VISUAL_USER_SELECTED` | When opening the gallery in the default `DCIM/Camera` folder | Shows every photo in the folder, including photos from other apps or previous installations. Denial keeps Prisme's own photos visible; Android 14+ can grant selected photos only |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` | Only when choosing **Expert + position** in the privacy selector | Adds GPS coordinates to photos: latest recent fix, otherwise a single fix requested at capture time (2.5 s timeout), with no continuous tracking. Selecting Strict or Expert disables location |

No other sensitive permission is requested. Media read access is never needed for a custom SAF folder chosen in Settings. An internal signature permission (`DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`) is added by AndroidX for dynamic receivers; it is only granted to apps signed with the same key.

### Photo metadata

| Mode | Processing |
|---|---|
| **Strict** (default) | The photo is decoded, oriented, cropped if needed, then re-encoded as JPEG. No EXIF, GPS, XMP, comment or thumbnail is written. Location is forced off. |
| **Expert** | At 4:3 or 16:9, the raw camera JPEG is kept as-is (including technical EXIF). At 1:1, center cropping requires re-encoding, so EXIF is removed. Location stays off. |
| **Expert + position** | Same as Expert, plus GPS coordinates added to each photo after granting Android location permission. |

**Known limitation:** videos are not scrubbed yet. Their MP4 container may contain creation date, software, encoding parameters or location. Remuxing is planned.

### Verify it yourself

```bash
# Actually declared permissions (no INTERNET / ACCESS_NETWORK_STATE lines expected)
"$ANDROID_HOME/build-tools/37.0.0/aapt2" dump permissions app/build/outputs/apk/debug/app-debug.apk

# Photos: strict mode = no EXIF/GPS/XMP group
exiftool -a -G1 -s /tmp/prisme-photos/PRISME_*.jpg
```

Airplane mode should not affect any feature. Android backups are disabled (`allowBackup="false"`), so reinstalling clears settings but not photos stored in MediaStore.

## Design

- **Material 3 Expressive** through Compose Material 3 `1.5.0`: expressive theme, pill shapes, expressive motion, Material You dynamic colors and a fallback mint / amber / violet palette.
- **One lens per screen.** The off-black viewfinder remains the main surface; the header only contains the requested controls: **settings, flash, timer, ratio** (`4:3`, `1:1`, `16:9`). In Video mode, the header shrinks to settings and audio.
- **Honest framing.** 4:3 (default) and 1:1 are displayed between black bars with controls in those bars; 16:9 fills the width and lets controls float over a gradient. The viewfinder frame is computed from the actual space between bars.
- **Precision zoom on a half-circle.** Long-pressing a zoom preset opens a half-circle dial: 180° arc, ticks, thumb, current value and min/max bounds. Horizontal dragging rotates the thumb along the arc on a logarithmic scale (more travel around 0.5×–2×). A simple tap still jumps directly to the preset.
- **Full-folder gallery.** The circular bottom-left thumbnail opens a full-screen gallery of the configured folder, grouped by date, with pagination, swipe/zoom viewer, retouch, EXIF editing/removal, sharing and deletion. Without media permission on the default folder, only Prisme photos are listed and a banner offers access to the whole folder.
- **Ergonomic privacy toggle.** Tapping the viewfinder privacy button cycles **Strict → Expert → Expert + position**, with a confirmation snackbar and a tinted button (mint for Expert, amber for position) when a non-default mode is active. Long-pressing it opens Settings scrolled to and highlighting the privacy section, where the three choices are shown side by side with what each mode keeps.
- **Long-press shortcuts to settings.** Long-pressing any quick-bar button (ratio, flash, timer, HDR, privacy, audio, quality) opens Settings directly on the matching option, scrolls it into view and briefly highlights its row.
- **Typography**: Manrope (static 400–800 instances, OFL license) for titles and labels.

## Architecture

```
app/src/main/java/dev/spitzerl/prisme/
├── camera/      CameraBinder, AutoFocusRecovery, PreviewLayout, ZoomMath: CameraX binding, focus recovery, framing, zoom
├── data/        PhotoStore + MediaStorePhotoStore: MediaStore reads and writes
├── privacy/     PhotoProcessor, AndroidLocationSource: metadata policy
├── settings/    AppSettings, PhotoRatio + DataStoreSettingsRepository
├── core/        AppContainer: manual dependency graph
└── ui/          Compose: camera, gallery, settings, parity, theme, components
```

Key choices:

- **CameraX `1.7.0`** for the viewfinder, `ImageCapture` and `VideoCapture`; no fork of a vendor camera app.
- **Controlled photo pipeline**: capture arrives in memory, goes through `PhotoProcessor`, then is written to MediaStore. Strict mode guarantees EXIF-free re-encoding; 1:1 cropping is centered after orientation.
- **Focus and lens recovery**: tap-to-focus releases its one-shot AF lock as soon as the scan completes and keeps metering on the tapped point in continuous AF. `AutoFocusRecovery` watches Camera2 metadata to release stale locks and recover a macro-stuck ultrawide lens.
- **Tested geometry**: `PreviewLayout.frame(...)` places the 4:3 / 1:1 viewfinder between bars and lets 16:9 extend under controls. `ZoomMath.toFraction` / `fromFraction` convert between zoom ratio and 0..1 position on the half-circle.
- **Reactive settings**: DataStore exposes a `Flow<AppSettings>`; screens recompose and Strict mode forces location to `false` even if an inconsistent value was stored.
- **Permissions at the right time**: camera on the home screen, microphone when switching to Video, photo access when opening the gallery in the default folder (denied without breaking Prisme's own photos), location only when selecting Expert + position and denied without changing the previous privacy mode.
- **No heavy DI or third-party navigation**: `AppContainer`, Compose screen state and `BackHandler` are enough for this size.

## Build and install

### Requirements

- JDK 21 recommended (tested with Temurin 21; JDK 17 should suffice, JDK 25 without `javac` does not work)
- Android SDK with:
  - `platforms;android-37.1`
  - `build-tools;37.0.0`
  - `platform-tools`
- The SDK can be installed from Android Studio or with `sdkmanager`:

```bash
sdkmanager "platforms;android-37.1" "build-tools;37.0.0" "platform-tools"
```

Create `local.properties` (ignored by Git) or export `ANDROID_HOME`:

```properties
sdk.dir=/path/to/Android/Sdk
```

### Debug build and installation

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The debug APK uses application ID `dev.spitzerl.prisme.dev` so it can coexist with a release build.

### Release build

```bash
./gradlew :app:assembleRelease
```

Without environment variables, the project produces an **unsigned** release APK (`app/build/outputs/apk/release/app-release-unsigned.apk`). To produce the signed APK (`app-release.apk`), provide the release key through the environment:

```bash
export PRISME_KEYSTORE_PATH=/path/to/prisme-release.jks
export PRISME_KEYSTORE_PASSWORD='...'
export PRISME_KEY_ALIAS=prisme
export PRISME_KEY_PASSWORD='...'
./gradlew :app:assembleRelease
```

Never commit a keystore or password. R8 minification and resource shrinking are enabled.

### Distribution and updates (GitHub Releases + self-hosted F-Droid repo)

Every `vX.Y.Z` tag (must match `versionName`, with a strictly increasing `versionCode`) triggers `.github/workflows/release.yml`, which:

1. builds the signed release APK;
2. creates the GitHub release with the APK attached as `Prisme-X.Y.Z.apk`;
3. publishes the APK and signed index to a self-hosted F-Droid repository on the `gh-pages` branch, served by GitHub Pages.

One-time GitHub repository setup:

1. Generate a long-lived signing key (back it up; it is required for in-place updates):
   ```bash
   keytool -genkeypair -v -storetype PKCS12 -keystore prisme-release.jks \
     -alias prisme -keyalg RSA -keysize 4096 -validity 10000
   base64 -w0 prisme-release.jks
   ```
2. Add in **Settings → Secrets and variables → Actions**:
   - `PRISME_KEYSTORE_BASE64`: base64 contents of the keystore;
   - `PRISME_KEYSTORE_PASSWORD`: keystore password;
   - `PRISME_KEY_ALIAS`: key alias (`prisme`);
   - `PRISME_KEY_PASSWORD`: key password (same as the keystore password with PKCS12).
3. Enable **Settings → Pages → Source: Deploy from a branch**, branch `gh-pages`, folder `/ (root)`. The branch is created by the first tag.
4. Update `versionCode` and `versionName` in `app/build.gradle.kts`, then push the tag:
   ```bash
   git tag v0.3.8 && git push origin v0.3.8
   ```

To receive updates in F-Droid: **Settings → Repositories → Add repository** and enter:

```
https://spitzerl.github.io/prisme-camera/fdroid/repo
```

F-Droid verifies the index with the repository signing key and automatically offers versions whose `versionCode` is higher. Displayed metadata (description, license, category) lives in `fdroid/metadata/dev.spitzerl.prisme.yml`. The key used to sign the APK also signs the repository index: if it changes, users must remove and re-add the repository and reinstall the app.

Quick add link for F-Droid: `fdroidrepos://spitzerl.github.io/prisme-camera/fdroid/repo?fingerprint=E57D19225284F41F1B5011D639A43CFA0ADC28D96D5DF5573713A4720229468B`.

### Orion Store

Prisme is compatible with Orion Store: the signed APK is published in GitHub releases as `Prisme-X.Y.Z.apk` (single universal APK) and the GitHub Pages pages expose a direct link to the APK. To add it manually in Orion, share the GitHub repository URL `https://github.com/spitzerl/prisme-camera` to Orion or paste it (or the F-Droid repository URL `https://spitzerl.github.io/prisme-camera/fdroid/repo`) into Orbit.

### Installing on Android

1. Install the APK with `adb install` or from a file manager.
2. Open Prisme and allow camera access.
3. Prisme remains an ordinary app: the system camera still handles capture requests from other apps. For regular photography, launch Prisme from the app drawer or a home-screen shortcut.
4. Expert mode and location are off by default; no network connection is possible.

Device-specific behavior (logical camera, zoom presets, macro switching, stabilization, 4K, system shortcuts) is documented in [`docs/COMPATIBILITY.md`](docs/COMPATIBILITY.md).

## Tests and verification

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

| Check | Result |
|---|---|
| `AppSettingsTest` (defaults, location forced off in Strict, Expert modes, ratios) | ✅ |
| `QuickBarSettingsTest` (per-mode defaults, ordering, persistence encoding, reorder helper) | ✅ |
| `ZoomMathTest` (bounds, round-trip, wide zoom range, clamping, degenerate range) | ✅ |
| `ZoomWheelDragTest` (adaptive gain, speed, sensitivity, drag direction) | ✅ |
| `ZoomRulerTest` (ticks, presets, major ticks, inverted range) | ✅ |
| `PreviewLayoutTest` (4:3/1:1 black bars, 16:9, short screens, unmeasured bars) | ✅ |
| `PhotoPrivacyTest` (strict/expert/location mapping, selector transitions) | ✅ |
| `AutoFocusRecoveryTest` (stale lock release, macro recovery, cooldowns, zoom-out exemption) | ✅ |
| `lintDebug` | ⚠️ CameraX 1.7 Camera2Interop opt-in/deprecation migration pending |
| `assembleDebug` / `assembleRelease` | ✅ |
| Merged manifest: `INTERNET` and `ACCESS_NETWORK_STATE` absent | ✅ verified with `aapt2` |
| Android 16 emulator (API 36, emulated camera): 4:3 viewfinder with black bars, 1:1, 16:9, ratio button cycle | ✅ visually and via screenshot analysis |
| Emulator: 1:1 Strict photo, 1392×1392, 0 EXIF tags | ✅ verified (`exifread`) |
| Emulator: Expert mode at 4:3 keeps EXIF; at 1:1, crop is re-encoded without EXIF | ✅ verified (`exifread`) |
| Emulator: long-press preset → half-circle, drag 1× → 2.1×, dismiss on release, 2× preset highlighted | ✅ visually verified |
| Emulator: read-only gallery with 3 thumbnails and full-screen viewer | ✅ visually verified |
| Emulator: 16:9 Video mode, recording with audio, MP4 file created | ✅ verified |
| Video: container tags (`creation_time`, etc.) present | ✅ observed — documented limitation, scrubbing planned |
| Physical-device hardware validation (lenses, zoom, stabilization) | ⏳ in progress; device notes in [`docs/COMPATIBILITY.md`](docs/COMPATIBILITY.md) |
| Real geolocation (GPS fix) | ⏳ permission tested; GPS fix not validated on emulator |

### Device validation checklist

- [x] First launch: home screen, camera permission requested only after user action. *(emulator)*
- [x] Header: settings, flash, timer and ratio; no filter button. *(emulator)*
- [x] Default 4:3 format with top and bottom black bars; 1:1 and 16:9 selectable and persisted. *(emulator)*
- [x] 1:1 Strict photo: square, no EXIF. *(emulator)*
- [x] Zoom: tap a preset, long-press + drag for the half-circle. *(emulator, 1×–10× range)*
- [x] Gallery: latest photo thumbnail, date-grouped grid, swipe/zoom viewer, retouch, EXIF editor, share and delete. *(build verified; on-device validation pending)*
- [x] Video with audio, stop button, file readable by `ffprobe`. *(emulator)*
- [x] Light/dark/system theme, dynamic colors, settings without a filter section. *(emulator)*
- [x] Tap-to-focus: release AF lock quickly, keep metering on the tapped point in continuous AF. *(physical device)*
- [x] Physical lens detection and macro recovery hook. *(physical device)*
- [ ] Real 0.5× / 1× / 2× presets, ultrawide switch and macro lens switching back. **To confirm on physical devices.**
- [ ] Sensor quality and real 4K video. **To confirm on physical devices.**
- [ ] Expert mode + location: coordinates added after permission. **Permission tested; real GPS fix to confirm.**
- [ ] Airplane mode: full flow without errors. **To redo on device.**
- [ ] Large font size and TalkBack on viewfinder and half-circle. **To redo on device.**

## Development

### Branches

`main` is always releasable. Every change starts from a short-lived branch and goes through a pull request:

| Prefix | Usage |
|---|---|
| `feat/` | new feature |
| `fix/` | bug fix |
| `docs/` | documentation only |
| `chore/` | tooling, configuration, dependencies |
| `refactor/` | reorganization without behavior change |
| `test/` | tests only |

### Commits

[Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/) are required:

```text
<type>(<scope>): <description>
```

Types: `feat`, `fix`, `docs`, `test`, `refactor`, `chore`, `perf`, `build`, `ci`. Common scopes: `camera`, `gallery`, `settings`, `privacy`, `ui`, `docs`, `ci`.

Examples: `feat(camera): add precision zoom dial`, `fix(privacy): keep strict mode on square crops`, `docs(parity): update v0.3 scope`.

See [`CONTRIBUTING.md`](CONTRIBUTING.md) for details and the pull request checklist.

## Roadmap

| Milestone | Contents |
|---|---|
| **v0.1 — foundation** | Photo/video camera, privacy, settings, Material 3 Expressive |
| **v0.2 — simplified viewfinder** | Filters and studio removed, 4:3 / 1:1 / 16:9 formats with black bars, precision zoom half-circle, read-only gallery |
| **v0.3 — device tuning** | Hardware validation, focus/lens recovery, stabilization tuning, Night mode via extension or dedicated pipeline, video metadata scrubbing through remuxing |
| **Later** | RAW/DNG, 50 MP photos, 4K60, local portrait mode, 2×–8× computational zoom, broader device-specific tuning |

Computational features are goals, not date commitments. The detailed register with status and rationale for each feature is in [`docs/PARITY.md`](docs/PARITY.md).

## License and credits

- **Author**: Lucafeine.
- **Code**: [GPL-3.0-or-later](LICENSE).
- **Manrope font**: © The Manrope Project Authors, SIL Open Font License 1.1 — see [`licenses/OFL-Manrope.txt`](licenses/OFL-Manrope.txt).
- **AndroidX, CameraX, Material Components, Media3**: Apache License 2.0.
- **Material Icons**: Apache License 2.0.
- Prisme uses no code, model, asset or trademark from third-party camera apps. Google, Android and Material names are used descriptively.
