# PICXY Messenger

Part of the **PICXY Suite** (`Communication`) — a 100% native minimalist Android app crafted with **Kotlin** & **Jetpack Compose**.

## Features
- **Liquid Glass UI** powered by [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) + new PICXY color palette (`#080808` → `#F4F4F0`)
- Bundled **Inter** typography + 100% official **Tabler Icons**
- **Conversations list** grouped natively from `Telephony.Sms` with snippets & unread counts
- **Incoming SMS notifications** that jump straight to the thread
- **Multipart SMS** — long messages split and send automatically
- **Thread view** with in/out bubbles, timestamps and live refresh
- **Send SMS** through the native `SmsManager` — works with any SIM, no internet needed
- New-thread composer with contact name lookup
- Built, tested, linted, and signed 100% on GitHub Actions
- **Unread badges, delete & dual-SIM** — local last-seen tracking, long-press delete, per-SIM sending

---

## 🎨 Color Palette

| Role | Hex |
| :--- | :--- |
| Main Background | `#080808` |
| Secondary Background | `#151515` |
| Cards & Panels | `#1B1B1B` |
| Inner Surface | `#202020` |
| Primary White | `#F4F4F0` |
| Secondary White | `#EDEDE8` |
| Soft White | `#E3E3DC` |

## 🏗 Architecture
Compose conversation list/thread over the SMS content provider; grouping, normalization and unread computation live in `MessengerLogic` (unit-tested). One `SmsReceiver` for inbound messages.

## 🔐 Permissions
- `android.permission.READ_SMS`
- `android.permission.SEND_SMS`
- `android.permission.READ_CONTACTS`
- `android.permission.READ_PHONE_STATE`
- `android.permission.POST_NOTIFICATIONS`

All permissions are requested at runtime with an explanation; nothing is uploaded — every operation is local to the device.

## ✅ Testing
- `./gradlew testDebugUnitTest` — address normalization, grouping, unread counts — pure JVM, no device needed.
- CI on every push: debug + release assemble, `bundleRelease`, non-blocking osv-scanner dependency report, and SHA-256 checksums published with the GitHub release.

## Liquid Glass UI

Readable bubbles identity: message bubbles stay solid; toolbar, sheets, dialogs and SIM chips are liquid glass.

- Shared design system in `ui/theme/` (`PicxyColors`, `PicxyTypography`, `PicxyShapes`, `PicxyDimensions`, `PicxyMotion`) and `ui/glass/PicxyGlass.kt` (`GlassSurface`, `GlassButton` variants, `GlassIconButton`, `GlassToggle`, `GlassChip`, `GlassProgress`, `GlassToolbar`, `GlassTabBar`, `GlassDialog`, `glassSheet`, `GlassScrim`).
- Real backdrop rendering via [Kyant0/AndroidLiquidGlass `backdrop` 1.0.0](https://github.com/Kyant0/AndroidLiquidGlass): one `rememberLayerBackdrop` host per activity, `drawBackdrop { vibrancy + blur + lens }` in every glass component — no fake translucency, no generic blur rectangles.
- Every control keeps a **functional opaque fallback** when no backdrop is present; 48dp touch targets, TalkBack roles, reduced-motion springs.
- Monochrome 9-hex palette, Inter typeface, Tabler Outline icons only (see `STANDARDS.md` in the suite).

## License

Licensed under the [GNU General Public License v3.0](LICENSE) — see [LICENSE](LICENSE) for the full text.
