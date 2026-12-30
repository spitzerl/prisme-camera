# Parity register — Prisme and mainstream Android cameras

This register describes what Prisme supports, plans or excludes compared with mainstream Android camera apps (Google Camera as a common reference). It serves as a reference for the interface, documentation and scope decisions.

- **Prisme**: version 0.3.8 (`dev.spitzerl.prisme`), in development.
- **Devices**: any Android 13+ smartphone. Hardware capabilities vary by model; device-specific notes live in [`docs/COMPATIBILITY.md`](COMPATIBILITY.md).
- **Comparison**: Google Camera and other mainstream Android camera apps as they generally work. Exact behavior varies with app version, Android distribution and settings; the descriptions below are indicative and not contractual.

## Statuses

| Status | Meaning |
|---|---|
| **Implemented in v0.2** | Present in the v0.2+ code and covered by the build, unit tests and available emulator/device checks. Physical-device validation remains ongoing for some items. |
| **Planned** | Considered after v0.2, with no date or delivery commitment. |
| **Not planned** | Out of project scope. |
| **Depends on OS** | Not controlled solely by Prisme: behavior is defined by the Android distribution, the device HAL, the default camera app or hardware. |

## Scope principles

- **A setting is only exposed when it has a real effect.** No dummy option, no “coming soon” entry in the interface. A `Planned` feature does not appear in settings until it works.
- **No network, no Play Services, no analytics, no account.** The app declares neither `INTERNET` nor `ACCESS_NETWORK_STATE`.
- **Device-agnostic.** Prisme works on Android 13+ smartphones. CameraX uses the logical camera and adapts to the lenses, zoom ranges and video capabilities exposed by the device. Device-specific behavior is tracked in [`docs/COMPATIBILITY.md`](COMPATIBILITY.md).
- **Zoom.** 0.5× (ultrawide), 1× (wide) and 2× (crop from the main sensor) are exposed when available on the device. Some camera apps go further with computational zoom. **Prisme does not implement computational zoom and does not claim equivalent quality beyond the optical/crop presets exposed by the device.**
- **Deliberately reduced scope.** Filters, a full editing studio and the Photo Picker are not included; the gallery now offers basic retouch, EXIF editing/removal, sharing and deletion without cloud features.
- **Google, cloud or account features out of scope.** Add Me, Best Take, Magic Editor, Video Boost, Zoom Enhance, Frequent Faces, Lens and cloud backup are explicitly excluded.
- **System shortcuts.** Double-press on the power button, the lock-screen shortcut and media capture intents depend on the OS: a third-party APK cannot claim them.

## Photo

| Setting / feature | Reference camera app | Prisme | Note |
|---|---|---|---|
| Photo capture | Main capture with automatic processing (multi-frame fusion, HDR+). | Implemented in v0.2 | CameraX capture. No multi-frame fusion or computational HDR. |
| 4:3 format | Default format, full sensor resolution. | Implemented in v0.2 | 3:4 viewfinder between top and bottom black bars, controls in the bars. 4:3 photo. |
| 1:1 format | Square crop depending on version. | Implemented in v0.2 | Centered square viewfinder with black bars. Photo is center-cropped after orientation. In Expert mode, cropping requires re-encoding without EXIF. |
| 16:9 format | Video/cinema format. | Implemented in v0.2 | 9:16 viewfinder full width; controls overlay the bottom of the image on a gradient. 16:9 photo. |
| Tap-to-focus | Yes. | Implemented in v0.2 | AF/AE/AWB on the tapped point, with a visual ring. The tapped point stays the metering region while continuous AF remains active. |
| Zoom presets 0.5× / 1× / 2× (+ 5× digital) | 0.5× (48 MP ultrawide), 1× (50 MP wide), 2× (optical quality from main sensor crop, no telephoto). | Implemented in v0.2 | CameraX logical presets according to the exposed range, plus pinch-to-zoom. |
| Precision zoom adjustment | Reference camera app zoom slider/arc. | Implemented in v0.2 | Long-press a preset and drag horizontally: graduated half-circle dial, logarithmic scale, current value, min/max bounds. Drag direction is inverted relative to finger travel. |
| Super Res Zoom (beyond 2×, up to 8×) | Computational digital zoom, up to 8× depending on version and conditions. | Not planned | Proprietary algorithm; Prisme does not implement it and does not claim equivalent quality beyond 2×. |
| HDR+ / auto HDR | Multi-frame fusion to extend dynamic range. | Planned | Advanced computational feature; roadmap not guaranteed. |
| Night mode (Night Sight) | Long exposures and fusion for dark scenes. | Planned | Roadmap not guaranteed. Depends on camera extensions provided by Android and the device. Current Night mode only uses available low-light boost and exposure compensation. |
| RAW / DNG | RAW or JPEG+RAW capture depending on advanced settings and version. | Planned | Roadmap not guaranteed. A DNG contains rich metadata: a dedicated policy is required before support. |
| Ultra HDR | HDR JPEG with gain map on recent versions. | Planned | Roadmap not guaranteed. Gain-map technical metadata must be preserved even in Strict mode. |
| 50 MP mode | Full 50 MP capture on the wide lens, depending on version and settings. | Planned | Roadmap not guaranteed. |
| Portrait mode | Background blur and related processing. | Planned | Roadmap not guaranteed. |
| Panorama | Panning guidance and stitching. | Planned | Roadmap not guaranteed. |
| Motion Photo | Records a short moment around the photo, used notably by Google Photos. | Not planned | Format and playback tied to the Google ecosystem. |
| Macro focus | Close focus through the macro-capable ultrawide lens, usually with automatic switching. | Depends on OS | No dedicated Macro mode: CameraX uses the logical back camera and the HAL chooses the ultrawide lens at close range when the device HAL exposes it. Prisme monitors Camera2 metadata to recover a macro-stuck lens. On a device without a macro sensor, switching simply does not happen. |
| Flash | Automatic, on or off flash. | Implemented in v0.2 | Photo flash control in the viewfinder header; screen flash on the front camera. |
| Timer | Countdown before capture. | Implemented in v0.2 | 3 s or 10 s, in the viewfinder header. |
| Grid | Displayable composition grid in the viewfinder. | Implemented in v0.2 | Rule-of-thirds guides in the image frame. |
| Stabilization | Automatic preview/video stabilization depending on version. | Implemented in v0.3 | Electronic stabilization only active in Video mode; optical stabilization follows the app setting. Preview EIS is disabled in photo mode to keep zoom/pan responsive. |

## Video

| Setting / feature | Reference camera app | Prisme | Note |
|---|---|---|---|
| Video recording | Video capture with automatic stabilization and processing depending on version. | Implemented in v0.2 | CameraX capture in Full HD or 4K (standard frame rate), 16:9 viewfinder. **Video metadata scrubbing is not implemented.** |
| Video with sound | Records audio with video. | Implemented in v0.2 | `RECORD_AUDIO` permission is only requested for video with sound; microphone button in the header. |
| Video zoom | Presets and pinch during recording. | Implemented in v0.2 | Presets and precision adjustment available before and during recording; no Super Res Zoom. |
| 4K at 60 fps | 4K 60 fps option depending on version and settings. | Planned | Roadmap not guaranteed. |
| Slow motion | High-frame-rate slow-motion modes depending on version. | Planned | Roadmap not guaranteed. |
| Low-light video (Night Sight video) | Low-light video processing on recent versions, depending on model. | Planned | Roadmap not guaranteed. |

## Gallery

| Feature | Google Photos / stock gallery | Prisme | Note |
|---|---|---|---|
| Latest photo access | Thumbnail at the bottom of the viewfinder opening the gallery. | Implemented | Circular bottom-left thumbnail; icon when there are no photos. |
| Folder gallery | Full Google Photos gallery. | Implemented | Full-screen gallery of every image in the configured folder, grouped by date with pagination, swipeable viewer, pinch/double-tap zoom, retouch (rotate, mirror, centred crop ratios, brightness/contrast/saturation), EXIF viewing/editing/removal, share and delete. |
| Editing and filters | Many Google Photos edits. | Partially implemented | Basic retouch (rotation, mirror, centred crop, tone sliders). No filters, masks, AI editing or non-destructive history. |
| Built-in sharing | Sharing to apps and the cloud. | Implemented | System share sheet with a read-only URI grant. No cloud upload inside Prisme. |
| Photos from previous installations and other apps | Persistent library. | Depends on OS | With `READ_MEDIA_IMAGES` (or partial selection on Android 14+), every image in the default folder is listed; a custom SAF folder needs no media permission. Without access, only files created by the current installation are listed. Files remain in `DCIM/Camera`. |

## Privacy

| Setting / feature | Reference camera app | Prisme | Note |
|---|---|---|---|
| Network (`INTERNET`) | Mainstream Google camera apps belong to the Google ecosystem; some features go through the network. | Implemented in v0.2 | No `INTERNET` or `ACCESS_NETWORK_STATE` permission declared. |
| Account, Play Services, analytics | Integrated into the Google ecosystem. | Implemented in v0.2 | No account, no Play Services, no analytics. |
| Strict metadata mode (default) | Keeps rich photo metadata; adds location when geolocation is active. | Implemented in v0.2 | Photo is decoded, oriented, cropped if needed, then re-encoded without EXIF, GPS, XMP, comment or thumbnail; orientation is baked into pixels. |
| Expert mode (metadata kept) | No direct equivalent. | Implemented in v0.2 | Explicit opt-in from the privacy selector (viewfinder cycle or settings). At 4:3 or 16:9, the raw camera JPEG is kept (potentially sensitive technical EXIF). At 1:1, cropping re-encodes the photo without EXIF. |
| Photo geolocation | Adds location if permission is granted and the option enabled. | Implemented in v0.2 | Only via the explicit **Expert + position** choice; location permission is requested at that point and denial leaves the previous mode active. Recent location or single fix at capture (2.5 s timeout), without continuous tracking. Real GPS validation still to do on physical devices. |
| Video metadata scrubbing | No export scrubbing to our knowledge. | Planned | **Not implemented yet**: videos may keep date, software, encoding parameters, etc. |
| DNG / Ultra HDR technical metadata | DNG and Ultra HDR keep metadata required for rendering. | Planned | Not supported yet. |
| Cloud backup | Backup possible through Google Photos. | Not planned | Prisme writes locally only (MediaStore); Android backup disabled (`allowBackup="false"`). |

## Interface and shortcuts

| Setting / feature | Reference camera app | Prisme | Note |
|---|---|---|---|
| Material 3 Expressive interface | Stock camera UI, consistent with Android/Material You. | Implemented in v0.2 | Material 3 Expressive theme, dynamic colors, header limited to settings, flash, timer and format; `Photo · Video` modes. English by default, French when the system language is French; app name always Prisme. Portrait locked. |
| App settings | Photo and video settings built into the stock camera app. | Implemented in v0.2 | Photo format, grid, timer, flash, shutter sound, video quality, video sound, metadata, location, appearance, stabilization. No setting without effect. |
| Default camera app | System-selected camera app. | Depends on OS | Settings → App → Default camera app requests an OEM camera role when available, otherwise opens the system Default apps screen with an explanation. Android 11+ reserves capture intents to pre-installed camera apps. |
| Double-press on power button | System shortcut to the default camera app. | Depends on OS | A third-party APK cannot install this shortcut itself. |
| Lock-screen camera shortcut | Opens the camera app from the lock screen, depending on OS. | Depends on OS | Depends on the system and default camera app. |
| Media capture intents (`ACTION_IMAGE_CAPTURE`, `ACTION_VIDEO_CAPTURE`) | System camera app targeted by default by third-party apps. | Depends on OS | Prisme does not declare these intents; behavior depends on OS. |

## Out-of-scope features

The following features are **not planned**. They rely on Google services, accounts, proprietary models or processing, or are out of reach for a local app with no network or Play Services.

| Feature | Reference camera app | Prisme | Note |
|---|---|---|---|
| Add Me | Inserts the photographer into a group photo from multiple shots. | Not planned | Google/cloud feature. |
| Best Take | Builds a photo from a burst by choosing expressions. | Not planned | Google Photos ecosystem and account. |
| Magic Editor | Generative editing in Google Photos. | Not planned | Proprietary Google feature. |
| Video Boost | Cloud video processing. | Not planned | Requires a Google account and cloud. |
| Zoom Enhance | Generative AI zoom enhancement in Google Photos. | Not planned | Proprietary Google feature. |
| Frequent Faces | Remembers frequent faces to improve suggestions. | Not planned | Face recognition and Google profile. |
| Google Lens | Visual search, translation, text recognition through Google. | Not planned | Google service. |
| Cloud backup (Google Photos) | Backs up photos and videos to a Google account. | Not planned | See Privacy. |
| Built-in filters and editing | Edits through Google Photos or a third-party app. | Not planned | Removed in v0.2. |

## Maintaining this register

### Reference versions to freeze

| Item | Reference |
|---|---|
| Prisme | 0.3.8, `versionCode` 11, `dev.spitzerl.prisme` |
| Device | Any Android 13+ smartphone |
| OS | Android 13+ (API 33+) and vendor distribution — build to record |
| Reference camera app | Default camera app installed on the test device — to record |
| Register date | To fill in at hardware validation |

Until validation on physical devices is complete, “to record” fields stay empty: do not invent a version number. The frozen version will be the reference for all comparisons until the next register update.

### Update rules

- Describe the state of code merged on `main` for the stated version, never an intention.
- The “Implemented in v0.2” status describes merged code tested in development environments (JVM tests, lint, emulator/device checks). “Validated on device” is only added after a test on a physical device with the frozen build.
- An unimplemented feature stays `Planned`, `Not planned` or `Depends on OS`.
- Any change to permissions, metadata or storage updates `docs/PRIVACY.md` in the same PR.
- For each new Android or reference-camera version, and each Prisme release, re-read `Planned` rows without promoting them without an explicit decision.

### Pull request checklist

- [ ] Added, changed or removed rows have an exact status.
- [ ] Every new “Implemented” row is actually covered by code and tests; device validation is tracked separately.
- [ ] No setting without effect is exposed; no `Planned` feature appears as available in the UI.
- [ ] No Super Res Zoom or Google/cloud parity claim.
- [ ] Known privacy limitations (notably video metadata and 1:1 re-encoding in Expert mode) are always mentioned.
- [ ] `docs/PRIVACY.md` is up to date if permissions, metadata, storage or data flows change.
- [ ] The reference version and register date are updated if the reference camera app or Android distribution changed.
