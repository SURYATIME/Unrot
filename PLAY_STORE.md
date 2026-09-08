# Play Store Submission Notes

## Foreground service declaration

- **Type:** `specialUse`
- **Subtype:** Digital wellbeing usage monitoring
- **Justification:** Unrot runs a foreground service to poll `UsageStatsManager` and show a live remaining-time notification while monitored apps are in the foreground. This is essential for timely blocking when daily budgets expire.

## Accessibility Service

Unrot v0.11 does **not** use the Accessibility Service API. App-level timers only (no feed-level detection).

## Target API

- `minSdk`: 29
- `targetSdk`: 35

## Store listing highlights

- Reduce mindless scrolling with intentional friction
- Daily timers per app or bucket
- Breathing break to earn extra time (escalating effort)
- Hard mode and scheduled blocks
- All data stays on-device

## Pre-launch checklist

- [ ] Test overlay on Pixel, Samsung, Xiaomi, OPPO devices
- [ ] Verify FGS starts correctly on Android 14+
- [ ] Upload privacy policy URL (use PRIVACY.md content)
- [ ] Complete Play Console `specialUse` FGS declaration form
- [ ] Screenshot onboarding, home, block, and analytics screens
