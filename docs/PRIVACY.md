# Privacy and threat model

Reference document for **Prisme 0.3.8** (`dev.spitzerl.prisme`). It describes what data the app processes, where it goes, what it protects and what it does not protect yet.

> **Scope.** Prisme 0.3 is in development. This document defines the policy and intended guarantees; unimplemented items are explicitly marked (“not covered”). The commands in the “Verify it yourself” section let you check the published build.

## Summary

| Topic | v0.3.8 policy |
|---|---|
| Network | No `INTERNET` or `ACCESS_NETWORK_STATE` permission; no Play Services, analytics, ads or accounts. |
| Storage | Local, through MediaStore: `DCIM/Camera` (photos and videos). |
| Permissions | `CAMERA`; `RECORD_AUDIO` only for video with sound; `READ_MEDIA_IMAGES` (and `READ_MEDIA_VISUAL_USER_SELECTED` on Android 14+) when opening the gallery in the default `DCIM/Camera` folder, optional; `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` only when the user chooses “Expert + position” in the privacy selector. |
| Photo metadata | Strict mode by default: re-encoding without EXIF/GPS/XMP/comment/thumbnail, orientation baked into pixels. Expert mode: raw JPEG kept at 4:3 and 16:9, except mirrored selfies or 1:1 crops that re-encode without EXIF. |
| Video metadata | **Not scrubbed yet**: known limitation. |
| Gallery | Shows every image in the configured folder. Without media access (or partial selection) the default folder exposes only Prisme's own files. Offers retouch, EXIF editing/removal, share and delete; writes to other apps' files go through Android's system consent dialog. Videos are not listed. |
| Android backup | Disabled (`allowBackup="false"`, extraction rules excluding everything). |

## Threat model

### What Prisme tries to prevent

- **Exfiltration by the app or its dependencies**: without network permission, Android denies sockets to the app. No network, advertising, analytics or Play Services SDK is included. No account.
- **Unintentional disclosure through files**: by default, saved photos no longer contain EXIF, GPS, XMP, comments or thumbnails. Orientation is applied to pixels so the image stays upright without an EXIF tag.
- **Non-consensual location collection**: no location permission is requested in Strict mode or in Expert mode. It is only requested after the user explicitly chooses “Expert + position” in the privacy selector.
- **Third-party collection through the ecosystem**: no Play Services, no advertising ID, no account, no telemetry.

### What Prisme does not protect against

- **Compromised device or malicious OS**: root, modified OS, spyware app, accessibility service or physical access to an unlocked device.
- **Video metadata**: not scrubbed (see below).
- **1:1 crop in Expert mode**: cropping requires re-encoding; the resulting square photo does not contain the raw photo's EXIF. This is a protective side effect, not a general guarantee of Expert mode.
- **Metadata added afterwards**: when sharing, the receiving app may add, keep or remove metadata, recompress the file, rename it or store it off-device. Prisme has no control after sharing.
- **Other apps and third-party backups**: files in `DCIM/Camera` live in shared storage. Any app with photo/video access (or the user through USB, MTP or `adb`) can read, copy or sync them, including to a cloud. `allowBackup="false"` protects Prisme's private data, not MediaStore files.
- **Timestamps and file names**: modification dates and file names remain visible on-device and during transfer, even when the file no longer contains an EXIF date.
- **Data at rest**: Prisme does not encrypt saved files. Anyone who can read shared storage can read photos and videos.

## Data flow

Everything stays on the device:

```text
Sensor / microphone
  └─> CameraX (app memory)
        ├─> Strict mode: decode, orient, optional crop, re-encode without EXIF
        │                 └─> MediaStore: DCIM/Camera
        └─> Expert mode: raw JPEG kept at 4:3 / 16:9, re-encoded at 1:1 or mirrored selfies
                          (+ location if the option is enabled)
                          └─> MediaStore: DCIM/Camera

Gallery ──> MediaStore query for all images in DCIM/Camera (scoped to own files without READ_MEDIA_IMAGES) or the selected SAF folder
Settings ──> app private storage (Jetpack DataStore)
Network  ──> none
```

- No data is sent to Prisme, Google or any third party by the app.
- No server, no account, no analytics, no advertising identifier.
- No connection to a cloud library.

## Permissions

| Permission | When it is requested | Purpose | If denied |
|---|---|---|---|
| `android.permission.CAMERA` | On Prisme's home screen, after tapping “Allow camera”. | Viewfinder, photo and video. | No photo or video; Prisme stays on the home screen. |
| `android.permission.RECORD_AUDIO` | When switching to Video mode with sound enabled, or on the first recording with sound. Never for photos. | Audio track for videos with sound. | Video sound is disabled; video remains available without audio. |
| `android.permission.ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION` | Only when the user selects “Expert + position” in the privacy selector (viewfinder or settings). | Adds GPS coordinates to photos. | The mode stays at Strict or Expert without location; photos are saved without location. |
| `android.permission.READ_MEDIA_IMAGES` (and `READ_MEDIA_VISUAL_USER_SELECTED` on Android 14+) | When opening the gallery in the default `DCIM/Camera` folder. Never needed for a custom SAF folder. | Lists all images in the folder, including photos from other apps or previous installations. | Only Prisme's own photos remain listed; photos can still be taken and stored. |

Details:

- **Expected permissions**: the functional permissions above, plus the internal signature permission `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` added by AndroidX for dynamic receivers (granted only to apps signed with the same key). `ACCESS_NETWORK_STATE`, pulled in transitively by `media3-common`, is removed from the manifest with `tools:node="remove"`. The merged manifest must contain neither `INTERNET`, nor `ACCESS_NETWORK_STATE`, nor broad storage permission (`MANAGE_EXTERNAL_STORAGE`, `READ_EXTERNAL_STORAGE`).
- **Strict mode**: no location permission is requested, even if the user granted it to Prisme in the past; no location is collected in this mode.
- **Expert mode**: keeps technical EXIF but never requests location; choosing it also turns the stored location option off.
- **Privacy toggle and selector**: tapping the viewfinder privacy button cycles Strict → Expert → Expert + position and confirms the change with a short message; the button is tinted for Expert and for position. Long-pressing it opens Settings on the privacy section, where the three choices are shown side by side with what each mode keeps. Choosing Expert + position without permission requests location and leaves the previous mode active if denied.
- **Approximate location**: if Android only grants approximate location, Prisme uses the granted accuracy.
- **Revocation**: every permission can be revoked in system settings at any time; revocation takes effect for the affected features.

## Photo metadata modes

### Strict mode (default)

- The photo is decoded, oriented, cropped if the 1:1 format is selected, then re-encoded as JPEG without EXIF.
- Removes: EXIF (GPS, device model, capture date, settings), XMP, comments and embedded thumbnails.
- Handles orientation: the image is saved upright without relying on an EXIF tag.
- Adds no location and requests no location permission.
- Does not apply retroactively to already saved files.

### Expert mode (opt-in)

- Enabled only by an explicit choice in the privacy selector (viewfinder or settings); it is not the default behavior.
- At **4:3** and **16:9**, without location, the raw CameraX JPEG is kept as-is: technical EXIF, date, model and any thumbnail remain present. Exception: with “Mirror selfies” enabled on the front camera, mirroring requires re-encoding without EXIF.
- At **1:1**, center cropping is applied to pixels: the photo is re-encoded without EXIF, even in Expert mode.
- Location is a separate opt-in: the third choice, **Expert + position**, enables Expert mode with GPS coordinates and requests the Android location permission if needed. Choosing Strict or Expert always disables location. If the photo is re-encoded (1:1), coordinates are added to the re-encoded file.
- Switching back to Strict or Expert does not erase metadata from already saved files.

| Data | Strict (default) | Expert 4:3 / 16:9 | Expert 1:1 | Expert + location |
|---|---|---|---|---|
| EXIF (model, date, settings) | Removed | Kept | Removed by cropping | Kept at 4:3 / 16:9; removed at 1:1 |
| GPS | Removed, never added | Absent | Absent | Added to the photo |
| XMP, comments, thumbnails | Removed | Kept | Removed | Kept at 4:3 / 16:9; removed at 1:1 |
| Orientation | Upright image without EXIF tag | Kept | Upright image without tag | Kept or baked into pixels |
| Location permission | Never requested | Not requested | Not requested | Requested when Expert + position is chosen |

### Location: a single fix, not tracking

When the location option is active and a photo is taken, `AndroidLocationSource`:

1. checks fine and coarse permissions;
2. reuses a last known location less than 10 minutes old if available;
3. otherwise requests **one** fresh location from the GPS or network provider, with a 2.5 second timeout;
4. on failure, saves the photo without location.

No continuous listener is registered and no history is kept. Real GPS fix validation on a physical device remains to be done.

### Videos

As of v0.3.8, **video metadata scrubbing is not implemented**: Strict/Expert mode only applies to photos. A video recorded by Prisme may contain container or stream metadata: creation date, software or device hints, encoding parameters. Treat any video as potentially carrying metadata before sharing it. Scrubbing is planned (see `docs/PARITY.md`).

## Storage and gallery

- **Photos**: MediaStore, Images collection, relative folder `DCIM/Camera`, file `PRISME_yyyyMMdd_HHmmss.jpg`.
- **Videos**: MediaStore, Video collection, relative folder `DCIM/Camera`, file `PRISME_VIDEO_yyyyMMdd_HHmmss.mp4`.
- **Writing**: through MediaStore, without broad storage permission, or through the user-selected SAF folder.
- **Gallery**: the bottom-left thumbnail opens a full-screen gallery that queries all images in `DCIM/Camera` (or the selected SAF folder), sorted by date with pagination. Without `READ_MEDIA_IMAGES`, Android only returns files created by the current app; a banner offers full access. The gallery can retouch a photo (re-encoding, metadata stripped unless the user opts in), edit or remove EXIF/GPS metadata, share through the system sheet and delete. Deleting or writing another app's MediaStore file requires Android's system consent dialog; a SAF folder needs the folder grant.
- **Viewer**: swipeable full-screen viewer with pinch/double-tap zoom. Sharing grants a temporary read-only URI to the chosen app; no data is copied elsewhere by Prisme.
- **Settings**: app private storage (Jetpack DataStore), not shared with other apps.
- **Cloud**: none. Prisme performs no remote backup or sync.
- **Android backup**: disabled. The manifest declares `allowBackup="false"` and `fullBackupContent="false"`, and `dataExtractionRules` excludes the root for `cloud-backup` and `device-transfer`. Trade-off: reinstalling loses settings. This exclusion does not cover files written to MediaStore.

## What is not covered yet

- **Video metadata**: not scrubbed. Any video may contain a date, software or device hints, encoding parameters. Inspect the video with `ffprobe` before sharing it.
- **Embedded previews other than EXIF**: in Strict mode, the image is re-encoded from pixels, so source thumbnails and previews are not copied. Formats other than JPEG are not supported yet.
- **HDR gain maps (Ultra HDR / ISO 21496-1, JPEG_R, associated XMP)**: not handled. If Prisme one day produces or imports HDR files, the gain map and its technical metadata will need to be preserved even in Strict mode.
- **DNG / RAW**: not supported. A DNG is a metadata-rich TIFF, often with an embedded preview: it will require a dedicated policy.
- **Filesystem metadata**: timestamps and file names remain visible locally and during transfer.
- **Already saved files**: changing mode does not clean up existing files.
- **Sharing and downstream apps**: see “What Prisme does not protect against”.
- **Third-party backups and syncs**: `allowBackup="false"` does not cover a third-party app the user gives media access to.

## Verify it yourself

The debug package is `dev.spitzerl.prisme.dev` (`.dev` suffix); the release package is `dev.spitzerl.prisme`. Adjust commands and the build-tools path to the installed version.

### 1. Merged manifest: no network permission

```bash
./gradlew :app:assembleDebug
"$ANDROID_HOME/build-tools/37.0.0/aapt2" dump permissions \
  app/build/outputs/apk/debug/app-debug.apk
```

Expected: `CAMERA`, `RECORD_AUDIO`, `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION`, plus the internal signature permission `dev.spitzerl.prisme.dev.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. No line should mention `INTERNET` or `ACCESS_NETWORK_STATE`. Any other permission is a discrepancy to report.

```bash
find app/build/intermediates -path '*merged*' -name AndroidManifest.xml \
  -exec grep -nH -E 'INTERNET|ACCESS_NETWORK_STATE' {} +
```

No output expected.

```bash
./gradlew :app:dependencies --configuration debugRuntimeClasspath \
  | grep -Ei 'play-services|firebase|crashlytics|analytics|okhttp|retrofit'
```

No output expected (no network, advertising or analytics SDK).

### 2. Runtime permissions

1. Uninstall the app (`adb uninstall dev.spitzerl.prisme.dev`), reinstall it and launch it: no system permission should be requested at launch.
2. Tap “Allow camera”: only `CAMERA` is requested.
3. Switch to Video mode with sound: `RECORD_AUDIO` is requested at that point.
4. Open Settings → Confidentialité and choose Expert mode: no location request.
5. Choose Expert + position (or long-press the privacy button to reach it): `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` is requested at that point.
6. Deny each permission: the corresponding feature must become unavailable without crashing; denying location leaves the previous privacy mode active.

```bash
adb shell dumpsys package dev.spitzerl.prisme.dev \
  | grep -iE 'CAMERA|RECORD_AUDIO|LOCATION|INTERNET'
```

No network permission should appear.

### 3. Photos: metadata inspection

```bash
adb shell ls -l /sdcard/DCIM/Camera/
adb pull /sdcard/DCIM/Camera/ /tmp/opencode/prisme-photos/
exiftool -a -G1 -s /tmp/opencode/prisme-photos/<file>.jpg
exiftool -gps:all -a -G1 /tmp/opencode/prisme-photos/<file>.jpg
```

- **Strict mode**: no EXIF, GPS, XMP, comment or thumbnail group. `File:*`/`System:*` fields describe the file on disk and are not embedded.
- **1:1 format in Strict**: square dimensions, upright image, 0 EXIF tags.
- **Expert mode at 4:3 or 16:9 without location**: technical EXIF reappears, without GPS.
- **Expert mode at 1:1**: the square photo is re-encoded and contains no EXIF.
- **Expert mode with location**: GPS coordinates are present when the fix succeeded.

### 4. Videos: what remains

```bash
adb shell ls -l /sdcard/DCIM/Camera/
adb pull /sdcard/DCIM/Camera/ /tmp/opencode/prisme-videos/
ffprobe -v error -show_entries format_tags:stream_tags -of default=nw=1 \
  /tmp/opencode/prisme-videos/<file>.mp4
```

The presence of tags (`creation_time`, etc.) is expected: this is the known limitation. Check what is present before sharing a sensitive video.

### 5. Gallery

- After taking a photo, the bottom-left thumbnail shows the photo.
- Tapping the thumbnail opens the full-screen gallery. Without media access, only Prisme photos are listed; granting access (or choosing a SAF folder) shows every image in the folder.
- The viewer offers swipe/zoom, retouch, EXIF editing/removal, share and delete. Removing all metadata re-encodes the photo without EXIF/GPS/XMP and bakes orientation.
- Media read access is requested only for the default folder; declining keeps the gallery usable with Prisme's own photos.

### 6. Airplane mode and backup

1. Enable airplane mode, clear app data, relaunch it and walk through photo, video, formats, zoom and gallery: no step may require a network.
2. The structural proof remains the absence of network permission in the merged manifest.

```bash
"$ANDROID_HOME/build-tools/37.0.0/aapt2" dump xmltree \
  app/build/outputs/apk/debug/app-debug.apk --file AndroidManifest.xml \
  | grep -Ei 'allowBackup|fullBackupContent|dataExtractionRules'
```

Expected: `allowBackup` is `false`, `fullBackupContent` is `false`, and `dataExtractionRules` points to `@xml/data_extraction_rules`.

## To verify on the final build

- The four functional permissions, the AndroidX signature permission and the absence of any network permission.
- The actual timing of permission requests (camera, microphone, location).
- The absence of EXIF, GPS, XMP, comments and thumbnails on a Strict photo at 4:3, 1:1 and 16:9.
- Expert behavior at 4:3 / 16:9 (EXIF kept) and 1:1 (re-encoded).
- Real GPS fix in Expert + location mode on a physical device.
- Actual video container contents with `ffprobe`.
- Gallery scope after reinstall: own photos without media access, full folder with media access or a SAF folder.
- Media access request, partial selection on Android 14+ and system write/delete consent dialogs.
- Retouch save as copy vs replace, EXIF stripping, sharing and deletion on MediaStore and SAF.
