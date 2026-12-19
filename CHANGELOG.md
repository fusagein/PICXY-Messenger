# Changelog — PICXY Messenger

## 1.3.0 — 2026-12-17 (Liquid Glass design system)

- Shared PICXY Liquid Glass component system (surface, buttons, toggle, chips, toolbar, floating tab bar, dialog, sheet) on real Backdrop with solid fallback
- Theme tokens: PicxyShapes, PicxyDimensions, PicxyMotion (spring animation language)
- Screens migrated to glass controls (chips, dialogs, tab bars, toggles, primary actions)

## 1.2.0 — 2026-12-17 (Per-app feature deepening)

- Local unread badges per conversation (last-seen tracking, no provider writes)
- Long-press a conversation to delete it (provider delete with local-hide fallback)
- Dual-SIM picker above the composer (READ_PHONE_STATE, per-subscription send)

## 1.1.0 — 2026-12-17 (Phase 2 — Engineering Excellence)

- Incoming SMS notifications that open the right thread
- Multipart SMS sending (long messages split automatically)
- Notification permission flow (Android 13+)
- Unit tests for address normalization & conversation grouping

## 1.0.0 — 2026-12-17

- Initial public release (PICXY Liquid Glass UI)
