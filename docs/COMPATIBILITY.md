# Compatibility notes

Prisme targets **all Android 13+ smartphones** (API 33 minimum). It uses CameraX `1.7.0` and the logical back camera, so most capabilities come from the device camera HAL rather than from device-specific code.

Device-specific behavior and known quirks are collected here so the main README and in-app copy stay device-agnostic.

## What varies by device

| Capability | Behavior |
|---|---|
| Lenses and zoom presets | Presets (`0.5× / 1× / 2× / 5×`) only appear when inside the zoom range exposed by CameraX. Some devices expose a logical camera with zoom below `1×` (ultrawide); others report `minZoom = 1.0` even when a separate ultrawide camera exists, so `0.5×` is not offered. |
| Photo/video resolution | Full HD is requested by default; 4K is used only when the selected lens and `Recorder` expose a supported 4K profile. |
| Macro focus | Automatic close-focus switching is performed by the device HAL when it supports a macro-capable ultrawide lens. If the HAL leaves the preview unfocused or stuck on the close lens, `AutoFocusRecovery` watches Camera2 metadata and triggers a fresh AF scan; devices without a macro lens simply keep the main lens. |
| Stabilization | Optical stabilization (OIS) is requested through Camera2 only when the device reports the opt-in mode. Electronic video stabilization is enabled only in Video mode; photo mode deliberately leaves preview EIS off. |
| Tap-to-focus | Works on devices that expose CameraX focus/metering regions. The tapped point remains the AF/AE/AWB region while continuous autofocus stays active. |
| Night mode | Uses the device's low-light boost and exposure compensation when exposed. It is not a multi-frame computational night mode. |
| System shortcuts/intents | Media capture intents, lock-screen shortcuts and default-camera selection are controlled by Android/OS distribution, never by Prisme. |

## Google Pixel devices

- **Pixel 9**: logical rear camera exposes wide and ultrawide lenses through CameraX. Hardware includes a 50 MP wide sensor, a 48 MP ultrawide sensor with macro focus and a 10.5 MP front camera; there is no telephoto lens, so `2×` is a crop from the main sensor rather than an optical telephoto switch.
- **Macro switching**: close-up lens switching is handled by the Pixel camera HAL. When moving away from a close subject, the HAL can leave the ultrawide lens in a close-focus state; `AutoFocusRecovery` detects stale one-shot AF locks and unfocused/hunting macro-lens results and restarts focus.
- **Pixel 9 under GrapheneOS**: Prisme works as an ordinary third-party camera; system camera intents and lock-screen shortcuts remain owned by the OS camera app. Camera extensions and HAL lens-switching behavior depend on the GrapheneOS build installed.
- Other Pixel models may expose different lens sets, zoom ranges, stabilization modes or 4K profiles; the same generic checks apply.

## Other Android devices

- **Samsung, Xiaomi, Redmi, Oppo, Vivo and other vendor builds**: CameraX may report a logical zoom range of only `1×…` while exposing separate physical camera IDs for ultrawide/telephoto. In that case ultrawide access depends on the vendor HAL and the `0.5×` preset is hidden. Macro switching, OIS and 4K support also vary by model and firmware.
- **Devices without a macro lens**: close-up shots stay on the main lens; the macro recovery logic is inactive.
- **Devices with fixed-focus or EDOF lenses**: focus behavior depends on the HAL; tap-to-focus regions may be ignored.
- **Emulators**: the emulated camera often reports only a simple zoom range (for example `1×–8×`) and does not simulate multiple physical lenses or macro switching. Validate lens-specific behavior on a physical device.

## Reporting a device-specific issue

Include the device model, Android version/build, camera app version, whether the issue happens in Photo/Video/Night mode, the zoom preset used, and the observed behavior. Logs from `adb logcat` around camera opening and focus are helpful.
