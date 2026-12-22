# Contributing to Azan Reminder

Thank you for helping improve **Azan Reminder**! All calculations and features stay 100% offline and telemetry-free.

## Getting Started

1. Fork the repository and clone your fork:
   ```bash
   git clone https://github.com/GOD-SP3LL/azan-reminder.git
   cd azan-reminder/android-app
   ```
2. Verify the project compiles locally before making changes:
   ```bash
   ./gradlew assembleDebug
   ```

## Pull Request Guidelines

- Create a focused branch (`feat/<topic>`, `fix/<topic>`, or `docs/<topic>`) off `master`.
- Keep PRs cohesive and ensure XML layouts parse cleanly and `./gradlew assembleDebug` succeeds in CI.
- Never commit signing keystores (`*.jks`, `*.keystore`), local environment files (`local.properties`), or compiled binaries (`*.apk`).
- Describe UI changes clearly and include updated light/dark screenshots when modifying views or widgets.
