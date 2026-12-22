# Tasks: PocketFlow – Personal Expense Tracker

**Input**: Design documents from specs/002-pocketflow-personal-expense-tracker/

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/ui-contract.md, and quickstart.md

**Organization**: Tasks are grouped by user story. Verification tasks are included because the project constitution requires coverage of CRUD, calculations, filters/preferences, validation, persistence, and Activity recreation.

## Format

Every task uses - [ ] T### [P?] [US#?] Description with exact file paths. [P] marks work that can proceed in parallel after its listed prerequisites.

## Phase 1: Setup

**Purpose**: Align the existing Android module and shared visual/language resources with the implementation plan.

- [x] T001 Verify Java 11 and the required AppCompat, Material Components, RecyclerView, and ConstraintLayout dependencies in app/build.gradle.kts and gradle/libs.versions.toml; add only missing dependencies using the version catalog.
- [x] T002 [P] Replace starter app text and define Vietnamese shared strings, palette colors, and app theme in app/src/main/res/values/strings.xml, app/src/main/res/values/colors.xml, and app/src/main/res/values/themes.xml.
- [x] T003 Register DashboardActivity, AddEditTransactionActivity, and TransactionHistoryActivity and make DashboardActivity the launcher in app/src/main/AndroidManifest.xml.

---

## Phase 2: Foundational

**Purpose**: Establish shared package and activity conventions before story implementation.

- [x] T004 Create the minimal launcher DashboardActivity shell and its initial layout in app/src/main/java/com/example/pocketflow/activity/DashboardActivity.java and app/src/main/res/layout/activity_dashboard.xml so the app has a valid entry point for the first story.
- [x] T005 Add shared Vietnamese navigation, save, cancel, confirmation, empty-state, and storage-error string resources in app/src/main/res/values/strings.xml.

**Checkpoint**: Module dependencies, manifest entry points, and shared resources are ready for story work.

---

## Phase 3: User Story 1 — Record and manage transactions (Priority: P1) — MVP

**Goal**: Create, edit, validate, persist, and delete income and expense records with confirmation.

**Independent Test**: Create one valid income and expense, edit a saved record without duplicating it, reject invalid input without changing storage, cancel a deletion and verify the record remains, then confirm deletion and verify it is removed after app restart.

### Verification tasks

- [x] T006 [P] [US1] Add unit checks for required fields, positive amounts, valid type/category pairs, and rejection of future dates in app/src/test/java/com/example/pocketflow/business/TransactionValidatorTest.java.
- [x] T007 [P] [US1] Add SQLite CRUD and persistence checks for valid records and failed-write behavior in app/src/androidTest/java/com/example/pocketflow/database/TransactionDatabaseHelperTest.java.

### Implementation tasks

- [x] T008 [US1] Create the Transaction model with fields defined by data-model.md: Transaction.id, Transaction.description, Transaction.amount, Transaction.type, Transaction.category, and Transaction.date in app/src/main/java/com/example/pocketflow/model/Transaction.java.
- [x] T009 [US1] Create the six-column transactions table and implement SQLiteOpenHelper create/read/update/delete operations using data-model.md definitions for Transaction.id, Transaction.description, Transaction.amount, Transaction.type, Transaction.category, and Transaction.date in app/src/main/java/com/example/pocketflow/database/TransactionDatabaseHelper.java.
- [x] T010 [US1] Implement form validation, transaction type/category options, and future-date rejection per data-model.md Transaction.description, Transaction.amount, Transaction.type, Transaction.category, and Transaction.date in app/src/main/java/com/example/pocketflow/business/TransactionValidator.java.
- [x] T011 [US1] Build the Vietnamese add/edit XML form with description, amount, type, dependent category choices, date control, save, cancel, and delete action in app/src/main/res/layout/activity_add_edit_transaction.xml.
- [x] T012 [US1] Implement AddEditTransactionActivity to load an existing ID or create a new transaction, use DatePickerDialog, validate before writes, display Vietnamese database errors, and return a success result in app/src/main/java/com/example/pocketflow/activity/AddEditTransactionActivity.java.
- [x] T013 [US1] Add a localized delete confirmation dialog flow to AddEditTransactionActivity; cancellation must not call database deletion and confirmation must report success only after deletion succeeds in app/src/main/java/com/example/pocketflow/activity/AddEditTransactionActivity.java.
- [x] T014 [US1] Add transaction creation and editing navigation from the dashboard using explicit Intent extras/results in app/src/main/java/com/example/pocketflow/activity/DashboardActivity.java.

**Checkpoint**: Transaction CRUD and validation work independently of dashboard summaries and history filters.

---

## Phase 4: User Story 2 — Review monthly finances (Priority: P1)

**Goal**: Show correct current-month income, expenses, balance, largest expense, category totals, and recent transactions.

**Independent Test**: Load at least 20 transactions across multiple months and verify dashboard totals, largest expense, category sums, and recent rows against independently calculated expected values.

### Verification tasks

- [x] T015 [P] [US2] Add unit checks for current-month income, expenses, balance, largest expense, category sums, empty data, and month-boundary behavior in app/src/test/java/com/example/pocketflow/business/FinanceCalculatorTest.java.

### Implementation tasks

- [x] T016 [US2] Implement testable current-month finance calculations and newest-date ordering over an ArrayList of Transaction objects in app/src/main/java/com/example/pocketflow/business/FinanceCalculator.java.
- [x] T017 [US2] Build a responsive Vietnamese dashboard layout for month totals, balance, largest expense, category breakdown, recent transactions, and empty/unset states in app/src/main/res/layout/activity_dashboard.xml.
- [x] T018 [US2] Implement DashboardActivity data loading and rendering through the database and FinanceCalculator, format money using Vietnamese VND conventions, and refresh after returning from transaction entry/edit in app/src/main/java/com/example/pocketflow/activity/DashboardActivity.java.
- [x] T019 [US2] Add a RecyclerView row layout showing transaction description, amount, type/category, and date for dashboard recent records in app/src/main/res/layout/item_transaction.xml.
- [x] T020 [US2] Add responsive spacing, readable type distinction, and empty-state presentation for narrow/wide widths and portrait/landscape in app/src/main/res/values/dimens.xml and app/src/main/res/layout/activity_dashboard.xml.

**Checkpoint**: Dashboard summaries match expected current-month values without budget configuration.

---

## Phase 5: User Story 3 — Browse and filter history (Priority: P2)

**Goal**: Browse every transaction newest first, filter by All/Income/Expense, retain the filter, and open records for editing.

**Independent Test**: With dated income and expense records, verify newest-first order and exact membership for each filter; recreate the Activity and restart the process to verify the chosen filter remains selected.

### Verification tasks

- [ ] T021 [P] [US3] Add preference checks for default All and persistence/restoration of All, Income, and Expense filter values in app/src/test/java/com/example/pocketflow/preferences/FinancePreferencesTest.java.
- [ ] T022 [P] [US3] Add Activity checks for RecyclerView ordering, all three filters, selected-filter restoration, and row-to-edit navigation in app/src/androidTest/java/com/example/pocketflow/activity/TransactionHistoryActivityTest.java.

### Implementation tasks

- [ ] T023 [US3] Implement persistent history-filter access with stable ALL, INCOME, and EXPENSE values in app/src/main/java/com/example/pocketflow/preferences/FinancePreferences.java.
- [ ] T024 [US3] Build the Vietnamese history filter controls and RecyclerView layout in app/src/main/res/layout/activity_transaction_history.xml.
- [ ] T025 [US3] Implement TransactionAdapter using an ArrayList of Transaction objects, binding localized type/category/date/amount and click callbacks in app/src/main/java/com/example/pocketflow/adapter/TransactionAdapter.java.
- [ ] T026 [US3] Implement TransactionHistoryActivity to load newest-first records, apply the persisted filter, show a localized empty state, and open selected rows in AddEditTransactionActivity in app/src/main/java/com/example/pocketflow/activity/TransactionHistoryActivity.java.
- [ ] T027 [US3] Add navigation from DashboardActivity to TransactionHistoryActivity and refresh dashboard data after history edits or confirmed deletions in app/src/main/java/com/example/pocketflow/activity/DashboardActivity.java.

**Checkpoint**: History filtering and selection persistence work without changing transaction records except through the edit flow.

---

## Phase 6: User Story 4 — Set a monthly budget (Priority: P2)

**Goal**: Set/update the current month’s budget, retain independent month values, and show remaining budget including over-budget negatives.

**Independent Test**: Set the current month budget, verify remaining equals budget minus current-month expenses, check zero/unset/over-budget states, advance the controlled local month, and confirm the new month starts unset while the prior month value remains stored.

### Verification tasks

- [ ] T028 [P] [US4] Add checks for non-negative budget validation, distinct unset/zero values, month-key isolation, and month-specific reads/writes in app/src/test/java/com/example/pocketflow/preferences/FinancePreferencesTest.java.
- [ ] T029 [P] [US4] Add dashboard checks for current-month budget display, remaining-budget math, and negative over-budget values in app/src/androidTest/java/com/example/pocketflow/activity/DashboardBudgetTest.java.

### Implementation tasks

- [ ] T030 [US4] Extend FinancePreferences with per-month budget access using data-model.md Monthly Budget.monthKey and Monthly Budget.amount in app/src/main/java/com/example/pocketflow/preferences/FinancePreferences.java.
- [ ] T031 [US4] Add a Vietnamese current-month budget editor, validation messages, unset/zero distinction, and remaining-budget display to app/src/main/res/layout/activity_dashboard.xml and app/src/main/res/values/strings.xml.
- [ ] T032 [US4] Connect DashboardActivity budget edits and current-month remaining calculation using data-model.md Monthly Budget.monthKey and Monthly Budget.amount in app/src/main/java/com/example/pocketflow/activity/DashboardActivity.java.
- [ ] T033 [US4] Refresh budget display after preference writes and keep invalid values from changing the saved budget in app/src/main/java/com/example/pocketflow/activity/DashboardActivity.java.

**Checkpoint**: Each calendar month has a separate optional budget and the dashboard reflects the current month only.

---

## Phase 7: Polish and Cross-Cutting Verification

**Purpose**: Confirm end-to-end requirements across stories and supported phone configurations.

- [ ] T034 [P] Verify all visible interface text and category labels are Vietnamese string resources in app/src/main/res/values/strings.xml and all feature layouts under app/src/main/res/layout/.
- [ ] T035 [P] Verify the app has no network permission or required network dependency for core flows in app/src/main/AndroidManifest.xml and app/build.gradle.kts.
- [ ] T036 Verify orientation recreation preserves the active screen state and the history filter preference in app/src/androidTest/java/com/example/pocketflow/activity/ActivityRecreationTest.java.
- [ ] T037 Run the quickstart acceptance scenarios and record results in specs/002-pocketflow-personal-expense-tracker/quickstart.md.

---

## Dependencies and Execution Order

### Phase dependencies

- Setup (Phase 1) has no story dependencies.
- Foundational (Phase 2) depends on Setup and blocks all story work.
- US1 (Phase 3) depends on shared resources and manifest setup.
- US2 (Phase 4) depends on US1 transaction model, database reads, and dashboard entry point.
- US3 (Phase 5) depends on US1 transaction persistence and edit flow.
- US4 (Phase 6) depends on US2 dashboard and the shared preference class introduced in US3; it can begin after those prerequisites.
- Polish (Phase 7) depends on all four stories.

### User story dependencies

- **US1**: Starts after Phase 2; establishes transaction CRUD used by the later stories.
- **US2**: Follows US1 because the dashboard reads persisted transactions.
- **US3**: Follows US1 because history filters and row editing operate on persisted transactions; it can proceed in parallel with US2 once US1 is complete, except shared DashboardActivity integration task T027 should wait for US2’s DashboardActivity implementation.
- **US4**: Follows US2 and US3 because it extends DashboardActivity and FinancePreferences.

### Parallel opportunities

- Setup T001, T002, and T003 touch separate files and can proceed in parallel; T005 waits for T002 because both update strings.xml.
- In US1, T006 and T007 can be written in parallel; model/database work is sequential, while layout T011 can proceed alongside validator T010 after initial field definitions are agreed.
- In US2, T015 can be written alongside dashboard layout T017; the calculator T016 precedes Activity integration T018.
- In US3, T021 and T022 can proceed in parallel; row binding T025 is separate from the screen layout T024.
- In US4, T028 and T029 can be prepared in parallel; preference implementation T030 precedes dashboard integration T032.
- US2 and US3 can proceed in parallel after US1, with T027 waiting for both the history editing path and dashboard implementation.

## Parallel Examples

### User Story 1

- Start T006 (TransactionValidatorTest.java) and T007 (TransactionDatabaseHelperTest.java) independently.
- After shared field definitions are agreed, T011 (activity_add_edit_transaction.xml) can be built in parallel with T010 (TransactionValidator.java).

### User Story 2

- Start T015 (FinanceCalculatorTest.java) and T017 (activity_dashboard.xml) in parallel.
- T016 (FinanceCalculator.java) can proceed after the calculation cases in T015 are defined.

### User Story 3

- Start T021 (FinancePreferencesTest.java) and T022 (TransactionHistoryActivityTest.java) in parallel after US1.
- T024 (activity_transaction_history.xml) and T025 (TransactionAdapter.java) can proceed in parallel.

### User Story 4

- Prepare T028 and T029 in parallel; complete T030 before T032.

## Implementation Strategy

### MVP first

1. Complete Setup and Foundational phases.
2. Complete US1 transaction creation, editing, deletion, validation, and SQLite persistence.
3. Stop at the US1 checkpoint and verify CRUD, invalid-input rejection, deletion confirmation, and restart persistence before continuing.

### Incremental delivery

1. Add US2 dashboard summaries and verify calculations independently.
2. Add US3 history ordering/filtering and retained filter selection.
3. Add US4 month-specific budgets and dashboard remaining amount.
4. Complete cross-cutting layout, localization, offline, and recreation checks.

### Test policy

The constitution requires tests for transaction CRUD, derived calculations, filters/preferences, invalid-input rejection, persistence, and Activity recreation. Implement test tasks in their story phase and run the relevant build/tests before reporting that phase complete, as required by the constitution.


