# Unrot

Android app that reduces compulsive short-form video usage through daily timers, full-screen blocks, and friction-based breathing breaks.

## Features

- Monitor selected apps or shared buckets with daily time budgets
- Foreground usage tracking via `UsageStatsManager`
- Full-screen block overlay when budget expires
- Hold-to-complete 5-second breathing exercise to earn top-up time
- Escalating friction for repeated top-ups (longer breathing, smaller grants)
- Per-app hard mode (no bypass)
- Scheduled block windows with optional bypass toggle
- On-device analytics (7/30-day charts, streaks, block/breathing stats)
- Guided onboarding for required permissions
- OEM battery/autostart setup guides (Pixel, Samsung, Xiaomi)
- Boot receiver to restart monitoring after reboot

## Requirements

- Android 10+ (API 29)
- Android Studio Ladybug or newer
- JDK 17

## Build

1. Open in Android Studio
2. Let Gradle sync (Android Studio will download the wrapper if needed)
3. Run on device or emulator (API 29+)


## Permissions

| Permission | Purpose |
|------------|---------|
| Usage access | Detect foreground app |
| Display over other apps | Block overlay |
| Notifications | Live remaining-time notification |
| Foreground service | Background monitoring |
| Battery optimization exemption | Reliable monitoring on OEM devices |

## Architecture

- **UI:** Jetpack Compose + Material 3
- **DI:** Hilt
- **DB:** Room (all data on-device)
- **Services:** `UsageMonitorService` (foreground), `BlockActivity` (full-screen block fallback)

## Privacy

All usage data stays on the device. See [PRIVACY.md](PRIVACY.md).

## Play Store

See [PLAY_STORE.md](PLAY_STORE.md) for foreground service declaration and submission notes.

## Testing

```bash
./gradlew test
```

Unit tests cover escalation curve and schedule window logic.

## Project structure

```
app/src/main/java/com/unrot/
├── data/          # Room, repositories, UsageStats reader
├── domain/        # TimerEngine, EscalationEngine, ScheduleEngine
├── service/       # UsageMonitorService, BlockOverlayManager
├── receiver/      # Boot, daily reset, package replaced
└── ui/            # Compose screens
```
