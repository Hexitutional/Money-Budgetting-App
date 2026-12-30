# Project: Budget (working name) — personal budgeting & expense tracker

## Overview
Free, offline Android app to log income and expenses quickly with a calculator-style entry
screen, see monthly totals and net balance, browse previous months, view donut/pie charts
(by day, month or year), and track "gain goals" that are topped up whenever a side-gig pays out.
Local-only: no account, no ads, no internet.

## Read first (before every task)
- `docs/SPEC.md` — screen-by-screen behaviour. It is the source of truth for UI and logic.
- `docs/references/*.jpg` — screenshots of a reference app. Use them for layout and behaviour
  only. Do NOT copy its name, mascot, logo, icon artwork or exact colours. If you cannot view
  images, rely on `docs/SPEC.md`, which describes them in words.
- If SPEC.md and a screenshot disagree, SPEC.md wins. If SPEC.md is silent, ask me.

## Tech stack
- Kotlin only (no Java). Jetpack Compose + Material 3. MVVM + Repository, unidirectional data flow.
- Hilt (KSP), Coroutines + Flow, Room (exported schemas + migrations), DataStore Preferences for settings.
- Navigation Compose, single activity. `java.time` for dates.
- Charts: draw them by hand with Compose `Canvas`. No chart library.
- Icons: `material-icons-extended`, outline style (R8 strips unused icons in release). Approved.
- minSdk 26, targetSdk = latest stable. Gradle Kotlin DSL + version catalog.
- Any other new dependency: ask me first.
- Choose current stable versions and check Kotlin / KSP / Hilt / Room / AGP compatibility in the
  official docs. Never guess version numbers. On a version error, show me the exact error.

## Package structure
```
com.example.budget/
  data/      local (entities, DAOs, database, migrations, preset seed), repository, prefs
  domain/    model, money (formatting, parsing), usecase (month summary, chart aggregation,
             running balance, calculator evaluator)
  ui/        navigation, theme, components, entry, home, chart, balance, goals, settings
  di/
```

## Money and date rules (critical, never break)
- Money is a `Long` in minor units (cents/sen). NEVER use Float or Double for money in data or domain.
- Calculator input is parsed and evaluated with `BigDecimal`, then converted to minor units (HALF_UP, 2 dp).
- Amounts are stored positive. The sign comes from the type (INCOME or EXPENSE). Net = income - expenses.
- A transaction's date is a `LocalDate` stored as epoch-day `Long` (no timestamps, no timezone bugs).
  `createdAtMillis` is separate and only used for ordering within a day.
- Totals come from SQL (`SUM` / `GROUP BY`), not from summing lists in memory.
- ONE formatting function, `formatAmount(minor)`: whole amounts show no decimals ("-15", "150"),
  everything else shows 2 decimals ("-4.20"). Expenses get a leading minus. Never rely on colour alone.
- Currency is a setting (default MYR, 2 decimal places). No currency symbol in lists.

## Data model (Room, database v1)
- `CategoryEntity(id, name, type, iconKey, colorArgb, isPreset, sortOrder, isArchived)`
- `TransactionEntity(id, type, amountMinor, categoryId, note, dateEpochDay, createdAtMillis)`
  with indexes on `dateEpochDay` and `categoryId`
- `GainGoalEntity(id, name, targetMinor, createdAtMillis, isArchived)`
- `GoalContributionEntity(id, goalId, amountMinor, dateEpochDay, note)` (cascade delete with the goal)
- Preset categories are seeded once, in the database creation callback. Categories that have
  transactions are archived, never deleted.
- A goal contribution does NOT create an income entry by default. The contribution dialog has an
  "Also record as income" switch, off by default.

## Navigation
Bottom bar with 5 slots: **Home | Chart | + | Balance | Settings**.
The centre "+" is a raised accent-coloured circle that opens the Entry screen as a full-screen
route. It is not a tab. Details in `docs/SPEC.md`.

## UX principles
- Fast entry: + -> category -> amount -> check, in 4 taps or fewer.
- Dark theme is the design baseline (also support light via system setting). One accent colour.
- Touch targets at least 48dp. Long labels wrap to 2 lines and then ellipsize.
- Every list and chart has an empty state. Deleting shows an Undo snackbar.
- The numeric keypad is custom. The system keyboard appears only for the note field.

## Privacy
- No INTERNET permission. No analytics, no accounts, no networking libraries.
- Never log amounts, notes or category names to Logcat.
- Data stays on the device. Backup/export is planned after v1; ask me before adding it.

## Coding rules
- Kotlin official style. Small composables with state hoisting. No business logic in composables.
- No hardcoded UI strings (use `strings.xml`). No magic colours outside the theme/category palette.
- KDoc on public classes and functions.
- Do not change the database schema without telling me first.
- Keep previews for the key states (empty, normal, long text) of each screen.

## Testing
Unit tests are required for: the calculator evaluator (leading dot, repeated operators, trailing
operator, 2-decimal cap, long input, negative results), `formatAmount`, date-range helpers
(day / month / year, leap years), chart aggregation (shares add up, "Other" bucket), and running
balance. DAO tests run in `androidTest` with an in-memory database.

## Validation (MANDATORY)
- After EVERY code change run `bash scripts/validate.sh quick` (Windows: `scripts\validate.cmd quick`).
  Never report a task done on a failing run.
- Before marking a milestone done run `bash scripts/validate.sh full`. If a phone or emulator is
  connected and the task touched the database or the entry screen, also run `bash scripts/validate.sh device`.
- Fix every `[FAIL]` at its root cause, compile errors first, then re-run until `VALIDATION: PASS`.
- The loop is capped at 5 failed attempts. If the script prints `STOP:`, make no more edits,
  summarize what you tried, and ask me. If it reports an identical failure, change your approach.
- NEVER edit `scripts/validate.sh`, delete or weaken tests, disable lint rules, or add
  `@Suppress` or `// validate:ignore` just to pass. Ask me first.
- Full logs are in `build/validation/*.log`. Follow the `validation-loop` skill for details.
- Your final message for each task states: last validation mode and result, remaining warnings,
  files changed, and what I should test by hand on my phone.

## Workflow
- Work on ONE milestone at a time. Propose a short plan first and wait for my approval.
- Do not modify files outside the scope of the task.
- Do not change `AndroidManifest.xml` without telling me why.
- Tick the milestone checkbox below when done.

## Out of scope for v1 (do not build)
Accounts or cloud sync, bank import, transfers between accounts, multi-currency, recurring
transactions, receipt photos, per-category budgets, bar/line trend charts, widgets, custom categories.

## Milestones
1. [x] Project setup: Hilt, theme (dark + accent), 5-slot bottom bar with raised +, stub screens
2. [x] Data layer: Room entities, DAOs, seed presets, DataStore, repositories, tests
3. [x] Entry screen: category grid, calculator, date picker, note, check, edit mode
4. [x] Home: month selector, monthly summary, date-grouped list, edit and delete
5. [x] Chart: donut, Expenses/Income switch, Day/Month/Year filter, legend, ranked list
6. [x] Balance tab: month history with running total, gain goals and contributions
7. [x] Settings: stub first (currency, theme, about); full design later with me
8. [ ] Polish: empty states, accessibility, performance, release prep
9. [x] Customization: thousands separators in amounts, custom categories (name, colour, icon, archive/restore)
