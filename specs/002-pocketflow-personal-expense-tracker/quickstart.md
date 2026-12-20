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

