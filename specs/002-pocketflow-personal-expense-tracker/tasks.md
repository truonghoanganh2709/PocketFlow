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

- [x] T021 [P] [US3] Add preference checks for default All and persistence/restoration of All, Income, and Expense filter values in app/src/test/java/com/example/pocketflow/preferences/FinancePreferencesTest.java.
- [x] T022 [P] [US3] Add Activity checks for RecyclerView ordering, all three filters, selected-filter restoration, and row-to-edit navigation in app/src/androidTest/java/com/example/pocketflow/activity/TransactionHistoryActivityTest.java.

### Implementation tasks

- [x] T023 [US3] Implement persistent history-filter access with stable ALL, INCOME, and EXPENSE values in app/src/main/java/com/example/pocketflow/preferences/FinancePreferences.java.
- [x] T024 [US3] Build the Vietnamese history filter controls and RecyclerView layout in app/src/main/res/layout/activity_transaction_history.xml.
- [x] T025 [US3] Implement TransactionAdapter using an ArrayList of Transaction objects, binding localized type/category/date/amount and click callbacks in app/src/main/java/com/example/pocketflow/adapter/TransactionAdapter.java.
- [x] T026 [US3] Implement TransactionHistoryActivity to load newest-first records, apply the persisted filter, show a localized empty state, and open selected rows in AddEditTransactionActivity in app/src/main/java/com/example/pocketflow/activity/TransactionHistoryActivity.java.
- [x] T027 [US3] Add navigation from DashboardActivity to TransactionHistoryActivity and refresh dashboard data after history edits or confirmed deletions in app/src/main/java/com/example/pocketflow/activity/DashboardActivity.java.

**Checkpoint**: History filtering and selection persistence work without changing transaction records except through the edit flow.

---

## Phase 6: User Story 4 — Set a monthly budget (Priority: P2)

**Goal**: Set/update the current month’s budget, retain independent month values, and show remaining budget including over-budget negatives.

**Independent Test**: Set the current month budget, verify remaining equals budget minus current-month expenses, check zero/unset/over-budget states, advance the controlled local month, and confirm the new month starts unset while the prior month value remains stored.

### Verification tasks

- [x] T028 [P] [US4] Add checks for non-negative budget validation, distinct unset/zero values, month-key isolation, and month-specific reads/writes in app/src/test/java/com/example/pocketflow/preferences/FinancePreferencesTest.java.
- [x] T029 [P] [US4] Add dashboard checks for current-month budget display, remaining-budget math, and negative over-budget values in app/src/androidTest/java/com/example/pocketflow/activity/DashboardBudgetTest.java.

### Implementation tasks

- [x] T030 [US4] Extend FinancePreferences with per-month budget access using data-model.md Monthly Budget.monthKey and Monthly Budget.amount in app/src/main/java/com/example/pocketflow/preferences/FinancePreferences.java.
- [x] T031 [US4] Add a Vietnamese current-month budget editor, validation messages, unset/zero distinction, and remaining-budget display to app/src/main/res/layout/activity_dashboard.xml and app/src/main/res/values/strings.xml.
- [x] T032 [US4] Connect DashboardActivity budget edits and current-month remaining calculation using data-model.md Monthly Budget.monthKey and Monthly Budget.amount in app/src/main/java/com/example/pocketflow/activity/DashboardActivity.java.
- [x] T033 [US4] Refresh budget display after preference writes and keep invalid values from changing the saved budget in app/src/main/java/com/example/pocketflow/activity/DashboardActivity.java.

**Checkpoint**: Each calendar month has a separate optional budget and the dashboard reflects the current month only.

---

## Phase 7: Polish and Cross-Cutting Verification

**Purpose**: Confirm end-to-end requirements across stories and supported phone configurations.

- [ ] T034 [P] Verify all visible interface text and category labels are Vietnamese string resources in app/src/main/res/values/strings.xml and all feature layouts under app/src/main/res/layout/.
- [ ] T035 [P] Verify the app has no network permission or required network dependency for core flows in app/src/main/AndroidManifest.xml and app/build.gradle.kts.
- [ ] T036 Verify orientation recreation preserves the active screen state and the history filter preference in app/src/androidTest/java/com/example/pocketflow/activity/ActivityRecreationTest.java.
- [ ] T037 Run the quickstart acceptance scenarios and record results in specs/002-pocketflow-personal-expense-tracker/quickstart.md.

---

## Roadmap and Dependencies

Dependencies are explicit task IDs. `None` means only the completed T001-T037 baseline is required. No task may start before its listed dependencies pass.

## Phase 8: Foundation and sequential database migrations
- [ ] T038 [FND] Document v1 schema, non-destructive migration rules, rollback, and backup guidance in plan.md. Dependencies: none.
- [ ] T039 [FND] Refactor transaction CRUD and query ownership into TransactionRepository; restrict TransactionDatabaseHelper to SQLite lifecycle, schema/version, migrations, and database access needed by the repository. Update AddEditTransactionActivity, DashboardActivity, and TransactionHistoryActivity to use the repository, and add repository CRUD regression coverage without changing behavior or schema. Dependencies: none.
- [ ] T040 [FND] Implement the first concrete, additive SQLite migration for savings goals and goal movements in TransactionDatabaseHelper; add no CRUD/business logic and preserve the v1 transaction table and rows. Dependencies: T038, T039.
- [ ] T041 [FND] Integration-test the implemented T040 migration using a version-1 fixture with multiple transactions; assert every field, ID, row count, new schema constraints, and TransactionRepository access/CRUD behavior after upgrade, then induce a migration failure and assert transactional rollback leaves the old schema/data usable. Dependencies: T040.
- [ ] T042 [FND] Implement the next additive SQLite migration for recurring schedules and occurrences in TransactionDatabaseHelper; preserve transactions and savings-goal data and add no CRUD/business logic. Dependencies: T041.
- [ ] T043 [FND] Integration-test the implemented T042 migration from the prior supported schema; assert recurring constraints, preservation of transaction and goal rows, and induced-failure transactional rollback. Dependencies: T042.

## Phase 9: US5 Analytics
- [ ] T044 [US5] Test inclusive date-range filters, boundaries, reversed ranges, and empty ranges in AnalyticsCalculatorTest. Dependencies: none.
- [ ] T045 [US5] Test transaction-type filtering and income/expense result correctness in AnalyticsCalculatorTest. Dependencies: T044.
- [ ] T046 [US5] Test combined date-range and transaction-type filters in AnalyticsCalculatorTest. Dependencies: T044, T045.
- [ ] T047 [US5] Test daily/weekly/monthly chart bucket data and zero-value buckets in AnalyticsCalculatorTest. Dependencies: T044.
- [ ] T048 [US5] Test no-data chart and analytics empty states in AnalyticsCalculatorTest. Dependencies: T047.
- [ ] T049 [US5] Test current-versus-previous period totals and percentage behavior at zero prior value in AnalyticsCalculatorTest. Dependencies: T044.
- [ ] T050 [US5] Define analytics filter/result models and implement date/type transaction queries through TransactionRepository, reusing its transaction data-access boundary. Dependencies: T039, T044.
- [ ] T051 [US5] Implement AnalyticsService calculations, category ranking, chart series, and comparison. Dependencies: T045, T046, T047, T049, T050.
- [ ] T052 [US5] Implement AnalyticsActivity and accessible Vietnamese analytics layout, loading/error/empty states, chart descriptions and legends. Dependencies: T048, T051.

## Phase 10: US6 Expanded Budget (SharedPreferences only)
- [ ] T053 [US6] Test preference keys, total/category scope, month isolation, unset/zero and historical preference retention. Dependencies: none.
- [ ] T054 [US6] Test total/category spent, remaining, configurable threshold, 80% warning, 100% exceeded warning, and zero-limit behavior. Dependencies: T053.
- [ ] T055 [US6] Extend FinancePreferences CRUD for month-specific total/category budgets; SharedPreferences is sole authority. Dependencies: T053.
- [ ] T056 [US6] Implement BudgetService validation, expense matching, remaining and warning calculations. Dependencies: T054, T055, T050.
- [ ] T057 [US6] Implement BudgetActivity create/edit/delete coordination and Vietnamese layout. Dependencies: T056.

## Phase 11: US7 Savings Goals
- [ ] T058 [US7] Test optional target date and goal input validation. Dependencies: none.
- [ ] T059 [US7] Implement SavingsGoalRepository CRUD and GoalMovement persistence/history queries using schema from T040 and the repository/database boundary from T039. Dependencies: T039, T041.
- [ ] T060 [US7] Test contributions, withdrawals, rejected over-withdrawal and contribution-history ordering. Dependencies: T059.
- [ ] T061 [US7] Test pause/resume/complete lifecycle and completed/paused action rules. Dependencies: T059.
- [ ] T062 [US7] Test progress calculations and reached/exceeded target cases. Dependencies: T059.
- [ ] T063 [US7] Implement SavingsGoalService validation, movement rules, lifecycle and progress. Dependencies: T060, T061, T062.
- [ ] T064 [US7] Implement SavingsGoalsActivity coordination and Vietnamese goal/movement layouts. Dependencies: T058, T059, T063.

## Phase 12: US8 Recurring Transactions
- [ ] T065 [US8] Test frequency validation for daily/weekly/monthly/yearly schedules. Dependencies: none.
- [ ] T066 [US8] Test start/end date validation and next-due/month-end rules. Dependencies: T065.
- [ ] T067 [US8] Implement RecurringRepository CRUD and unique occurrence persistence using schema from T042 and the repository/database boundary from T039. Dependencies: T039, T043.
- [ ] T068 [US8] Test pause/resume/delete and duplicate occurrence prevention. Dependencies: T067.
- [ ] T069 [US8] Test idempotency, explicit confirmation, atomic transaction creation, and no automatic future-dated transactions. Dependencies: T067.
- [ ] T070 [US8] Implement RecurrenceService validation, due calculation, confirmation and schedule advancement. Dependencies: T066, T068, T069, T067.
- [ ] T071 [US8] Implement permission-aware local ReminderScheduler. Dependencies: T070.
- [ ] T072 [US8] Implement RecurringTransactionsActivity and Vietnamese schedule/upcoming/due/confirmation layouts. Dependencies: T070, T071.

## Phase 13: US9 Dashboard Integration
- [ ] T073 [US9] Implement dashboard read service combining transaction, analytics, preference budget, goal, and recurring repositories/services. Dependencies: T051, T056, T063, T070.
- [ ] T074 [US9] Integrate dashboard read service and loading/error/empty states in DashboardActivity. Dependencies: T073.
- [ ] T075 [US9] Implement navigation among dashboard, history, analytics, budget, goals and recurring screens. Dependencies: T052, T057, T064, T072, T074.

## Phase 14: Functional and integration tests
- [ ] T076 [US5] Test AnalyticsActivity date range, type, combined filters, chart rendering and empty state. Dependencies: T052.
- [ ] T077 [US7] Test goal screen optional date, contribution/withdrawal, ordered history, lifecycle and progress. Dependencies: T064.
- [ ] T078 [US8] Test recurring screen validation, lifecycle, explicit confirmation and prevention of duplicate/future actual transactions. Dependencies: T072.
- [ ] T079 [US9] Test dashboard transaction and analytics integration. Dependencies: T074, T076.
- [ ] T080 [US9] Test dashboard budget integration and empty/error states. Dependencies: T074, T057.
- [ ] T081 [US9] Test dashboard goal/recurring integration, navigation and refresh. Dependencies: T074, T075, T077, T078.

## Phase 15: UI/UX redesign
- [ ] T082 [US9] Define and audit shared XML design tokens for Light Mode surfaces, coral/pink brand accent, deep navy typography, semantic green/red/amber financial states, spacing, type hierarchy, restrained card shapes/elevation, chart readability, navigation, touch targets, contrast, and interaction states; confirm original branding without Monzo assets. Dependencies: T076, T077, T078, T079, T080, T081.
- [ ] T083 [US9] Apply the shared design system consistently to Dashboard, Analytics, Budget, Savings Goals, Recurring, Transaction History, and transaction entry/edit screens; preserve Java-bound IDs, Vietnamese copy, VND readability, responsive layouts, and all interactions. Dependencies: T082.

## Phase 16: Final acceptance
- [ ] T084 Run final full-app acceptance across every screen and flow, navigation, Vietnamese/VND, offline behavior, persistence/process reopen, screen recreation, migration/legacy data preservation, all unit/integration suites, Light Mode visual consistency, accessibility/responsive checks, and assembleDebug; record in quickstart.md. Dependencies: T083.

### Dependency graph

Migration: T038 (plan) and T039 (transaction repository boundary) -> T040 (goal schema implementation) -> T041 (goal migration integration test) -> T042 (recurring schema implementation) -> T043 (recurring migration integration test). No budget migration exists.
Analytics: T044 -> T045 -> T046; T044 -> T047 -> T048; T044 -> T049; {T039,T044} -> T050; {T045,T046,T047,T049,T050} -> T051 -> T052 -> T076.
Budget: T053 -> T054 and T055; {T054,T055,T050} -> T056 -> T057.
Goals: T040 -> T041; {T039,T041} -> T059 -> T060/T061/T062 -> T063 -> T064 -> T077.
Recurring: T042 -> T043; {T039,T043} -> T067 -> T068/T069; T065 -> T066; {T066,T067,T068,T069} -> T070 -> T071 -> T072 -> T078.
Dashboard: {T051,T056,T063,T070} -> T073 -> T074; {T052,T057,T064,T072,T074} -> T075; {T074,T076} -> T079; {T074,T057} -> T080; {T074,T075,T077,T078} -> T081; {T076,T077,T078,T079,T080,T081} -> T082 -> T083 -> T084.
