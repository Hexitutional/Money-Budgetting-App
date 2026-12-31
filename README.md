# Budget App

Free, offline personal budgeting and expense tracker for Android, built with Kotlin and Jetpack Compose (Material 3).

## Features

- **Fast entry**: calculator-style amount keypad, category grid, operator support, date picker (future dates blocked), optional note; edit and delete with Undo.
- **Home**: month selector, monthly Expenses/Income/Balance summary, date-grouped entries, expandable entry details.
- **Calendar**: month grid with per-day expenses (red) and income (green).
- **Chart**: donut chart, Expenses/Income switch, Day/Month/Year filter, top-4 + Other legend, ranked category list.
- **Balance**: all-time balance, month history with running total balance, gain goals funded by all-time income.
- **Customization**: thousands separators in amounts, custom categories with name, colour, icon and archive/restore.
- **Settings**: System/Light/Dark theme, currency (stub), JSON backup export/import (categories, transactions, goals and settings), About.

## Tech stack

Kotlin, Jetpack Compose + Material 3, MVVM with unidirectional data flow, Hilt (KSP), Coroutines + Flow, Room (exported schemas), DataStore Preferences, Navigation Compose. Min SDK 26.

## Build and validation

Open the project in Android Studio, or from a terminal:

```
./gradlew assembleDebug
./gradlew assembleRelease   # R8 optimized, unsigned; sign with your own release keystore
```

Run the project validation script (static checks, compile, lint, tests):

```
bash scripts/validate.sh quick    # static checks + assembleDebug
bash scripts/validate.sh full     # quick + lint + unit tests
bash scripts/validate.sh device   # full + instrumented tests on a connected device
```

On Windows use `scripts\validate.cmd` with Git Bash on `PATH`.

## Privacy

The app has no `INTERNET` permission, no accounts, no ads and no analytics. Data is stored locally in a Room database and DataStore preferences, Android cloud backup is disabled, and no amounts, notes or category names are logged. Backups are explicit JSON files you create or import yourself in Settings → Data.

## License

MIT — Copyright (c) 2026 Hexitutional. See [LICENSE](LICENSE).
