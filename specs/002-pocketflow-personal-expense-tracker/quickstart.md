# Quickstart: PocketFlow Validation

This guide describes validation to run during implementation. It does not implement application code.

## Prerequisites

- Android Studio with the project’s configured Android SDK and Gradle wrapper.
- An emulator or Android device using a supported project API level.
- A clean or known test dataset; note the device-local current month for date and budget checks.

## Build and automated checks

From the repository root in PowerShell:

    .\gradlew.bat assembleDebug
    .\gradlew.bat testDebugUnitTest
    .\gradlew.bat connectedDebugAndroidTest

Expected: the debug app builds, unit checks pass for business rules/preferences, and instrumentation checks pass for database and Activity behavior. The connected test command requires an available emulator/device.

## Manual acceptance scenarios

1. **Vietnamese dashboard and empty state**: Launch the app with no records. Confirm all visible text is Vietnamese, the current month is identified, empty summary states are clear, and VND is displayed in Vietnamese format.
2. **Create and validate**: Create a valid income and expense using the date picker. Try an empty required field, zero/negative amount, a category from the wrong type, malformed amount, and a future date. Invalid saves must show Vietnamese feedback and create or modify no record.
3. **Edit and delete**: Edit a transaction and confirm its ID-level record is updated rather than duplicated. Start deletion and cancel; verify the row and totals remain. Confirm a second deletion and verify the row and derived totals update.
4. **Dashboard calculations**: Use transactions on both sides of a month boundary. Independently calculate current-month income, expense, balance, largest expense, and category sums. Confirm only current-month rows contribute.
5. **Independent monthly budgets**: Set this month’s budget and verify that a different month starts unset when its date becomes current through controlled device-date/test setup. Confirm the original month’s value remains associated with that month and is not overwritten. Check unset, zero, and over-budget states.
6. **History filtering and ordering**: Create income and expense records on different dates. Confirm newest-first order and that All, Income, and Expense show the expected rows.
7. **Persistence and recreation**: Select a history filter, create transactions, and set budgets. Recreate the Activity and restart the process/app. Confirm records, per-month budgets, and filter selection remain.
8. **Failure and layout checks**: Where a controllable storage failure can be induced in a test environment, verify an error is visible and no failed operation is reported as successful. Check narrow and wide phone layouts and both orientations for readable content and usable controls.

## Related design

See [data-model.md](data-model.md) for fields, calculations, and validation, and [contracts/ui-contract.md](contracts/ui-contract.md) for screen-specific behavior.

## Recorded acceptance run

**Date**: 2026-12-23
**Environment**: JDK 17, Android SDK 36, API 36 x86_64 emulator.

| Scenario | Result | Evidence |
|---|---|---|
| Vietnamese dashboard, empty states, and VND | Pass | Dashboard instrumentation checks and emulator launch; resource-backed Vietnamese labels and VND values rendered. |
| Create, edit, and reject invalid transactions | Pass | `TransactionEditorAcceptanceTest` creates then edits one row without duplication; invalid zero amount leaves the saved record unchanged. `TransactionValidatorTest` covers empty fields, non-positive amounts, mismatched categories, and future dates. |
| Delete confirmation | Pass | `TransactionEditorAcceptanceTest` cancels deletion and verifies the row remains, then confirms deletion and verifies it is removed. |
| Monthly calculations and boundaries | Pass | `FinanceCalculatorTest` checks totals, balance, largest expense, category sums, empty data, and adjacent-month boundaries. |
| Separate budgets, unset/zero, and over-budget values | Pass | `DashboardBudgetTest` checks month isolation, invalid input, zero, remaining values, and negative over-budget results. |
| History ordering, filters, and persistence | Pass | `TransactionHistoryActivityTest` checks newest-first order, all filters, empty state, recreation, relaunch, and row-to-edit navigation. |
| Database persistence and failed operation reporting | Pass | `TransactionRepositoryTest` closes and reopens the repository, verifies stored fields and CRUD, and confirms missing-row update/delete return false. No UI storage-fault injection seam exists, so a forced SQLite failure was not simulated. |
| Recreation and responsive layouts | Pass | `ActivityRecreationTest` rotates the dashboard and checks its budget input, then recreates history and checks the selected filter. Dashboard was launched and inspected at 360×800, 900×1280, and 800×360 emulator sizes; content remains reachable by scrolling. |

**Commands**: With `JAVA_HOME` set to Eclipse Temurin 17.0.21 and Android SDK 36, `testDebugUnitTest assembleDebug connectedDebugAndroidTest` completed successfully after the shared UI redesign. Unit tests and debug assembly passed; the connected suite reported 43 tests, 0 skipped, and 0 failed on the API 36 x86_64 emulator. The run includes analytics filters/chart/empty state, budget CRUD and warnings, savings goal lifecycle/movements, recurring confirmation/idempotency, dashboard integration/navigation/error state, transaction editing/deletion, migration rollback/preservation, and `ActivityRecreationTest` for dashboard and history.

The final emulator launch showed the coral action, navy hierarchy, neutral surfaces, semantic income color, and rounded outlined controls in Light Mode. Dashboard content below the initial viewport remains reachable by scrolling; responsive size/orientation and accessibility descriptions are exercised by the connected UI tests. Offline core behavior is supported by the manifest having no `INTERNET` permission and no required network dependency. Persistence is verified through repository close/reopen, Activity relaunch, and stored preference/database checks. A controllable UI storage-fault injection seam is not present; database read-error presentation and failed repository operations are covered by tests.

