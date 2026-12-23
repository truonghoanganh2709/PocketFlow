# Implementation Plan: PocketFlow – Personal Expense Tracker

**Branch**: 002-pocketflow-personal-expense-tracker | **Date**: 2026-12-20 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from specs/002-pocketflow-personal-expense-tracker/spec.md

## Expansion Architecture and Data Plan

### Architecture

Retain the single Java 11 Android module, package `com.example.pocketflow`, XML UI, and simple MVC boundaries. `TransactionDatabaseHelper` owns SQLite lifecycle, schema, version, and migrations; `TransactionRepository` owns transaction CRUD and queries; services own business rules/calculations; Activities own UI and user interaction only. The current baseline still places transaction CRUD on `TransactionDatabaseHelper` and Activities call it directly; T039 explicitly moves that responsibility behind the repository without changing business behavior or schema. Add plain model classes, stateless business services, adapters, and a local notification scheduler behind testable interfaces. Keep `FinanceCalculator` behavior compatible; add analytics methods or a separate `AnalyticsCalculator` rather than changing existing summary semantics. SQLite remains the source of truth for transactions, savings goals/movements, and recurring schedules/occurrences. SharedPreferences is the only authoritative store for monthly total/category budgets and the history filter; budget spend is derived from transactions, with no SQLite budget entity or migration. Do not add cloud services, bank connections, or dependencies unless platform capability cannot meet a specified requirement.

### UI/UX design system

Apply the constitution’s original, Monzo-inspired Premium Fintech direction only in the final UI phase. Use Light Mode by default, white and very light gray surfaces, coral/pink as the brand accent, deep navy for important text, neutral gray for secondary text, and green/red/amber for positive/negative/warning financial states. Do not use the brand accent as a substitute for financial semantics. Establish shared XML color, typography, spacing, shape, elevation, and interaction tokens before screen-level styling. Keep cards restrained, financial numbers highly legible, charts readable on light backgrounds, and navigation consistent. Support responsive phone, landscape, and wide layouts; preserve accessible contrast, touch targets, and visible pressed/selected/disabled/error states. Use restrained motion and decoration, avoid dashboard card overload, and do not use Monzo logos, wordmarks, or proprietary assets.

### Planned data models

- `Transaction`: preserve current id, description, positive amount, type, category, and local date. Existing CRUD and calculations remain compatible.
- `BudgetPreference`: month key (`YYYY-MM`), scope (`TOTAL` or `CATEGORY`), optional canonical category, non-negative limit, configurable warning threshold (default 80%), stored only in SharedPreferences with stable keys; prior months are retained. Not a SQLite entity.
- `SavingsGoal`: id, name, positive target amount, saved amount derived from movements, optional target date, status (`ACTIVE`, `PAUSED`, `COMPLETED`), timestamps.
- `GoalMovement`: id, goal id, positive amount, direction (`CONTRIBUTION`, `WITHDRAWAL`), local date, optional note. Goal balance is the sum of signed movements; withdrawals may not exceed current saved amount. These rows are not transactions.
- `RecurringSchedule`: id, description, amount, type, category, frequency (`DAILY`, `WEEKLY`, `MONTHLY`, `YEARLY`), interval, start date, optional end date, next due date, status (`ACTIVE`, `PAUSED`, `DELETED`), timestamps.
- `RecurringOccurrence`: id, schedule id, occurrence date, state (`DUE`, `CONFIRMED`, `SKIPPED`), optional resulting transaction id, unique schedule/date identity. Confirmation creates one actual transaction and links it in one SQLite transaction.
- Analytics series, category rankings, dashboard totals, budget spent/remaining, and goal progress are derived values and are not persisted as authoritative totals.

### SQLite schema and safe migration

The current `TransactionDatabaseHelper` is schema version 1. The exact v1 definition is:

```sql
CREATE TABLE transactions (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  description TEXT NOT NULL,
  amount INTEGER NOT NULL,
  type TEXT NOT NULL,
  category TEXT NOT NULL,
  date TEXT NOT NULL
)
```

The table has no secondary indexes or foreign keys in v1. Its stable column order is `id`, `description`, `amount`, `type`, `category`, `date`; dates use the existing `YYYY-MM-DD` local-day text representation, and amounts are integer VND. The v1 database version is 1. Its current `onUpgrade()` is a no-op after removal of the former drop/recreate behavior; no schema change is needed for version 1. Do not bump the database version merely to add planning documents, budgets, or calculated values. Budget uses SharedPreferences and has no SQLite migration.

Before any new SQLite entity is introduced, document the v1 schema and non-destructive upgrade contract, then complete the first concrete additive migration. Its integration test creates a realistic version-1 fixture, applies the implemented migration, checks transaction preservation and new constraints, and induces a failure to verify transactional rollback. Only after that test passes may the recurring migration be implemented and its corresponding integration test run. Migration implementation must precede its test; the next migration must depend on the prior migration test. No concurrent changes to TransactionDatabaseHelper. Increase version only with concrete DDL. Implement ordered `if (oldVersion < N)` migration steps using additive `CREATE TABLE`/`ALTER TABLE` statements, preserving existing table and row values. Never call `DROP TABLE` on user data. Run all multi-step upgrades in SQLiteOpenHelper’s upgrade transaction and allow exceptions to roll back rather than swallowing failures. Preserve transaction column names, constraints, IDs, date representation, and CRUD behavior. Add indexes and foreign-key constraints deliberately, with `PRAGMA foreign_keys` behavior documented and tested; prefer restrictive/cascade rules only for newly defined owned rows and never cascade-delete transactions unintentionally.

Migration tests must create a realistic version-1 database with multiple transactions, force each supported upgrade path, and verify all six transaction fields, IDs, counts, transaction-repository CRUD usability after migration, and new-table constraints. Also test rollback on an induced migration failure and reopening after upgrade. Implement each upgrade with additive DDL inside SQLiteOpenHelper's transaction. On failure, propagate the exception so SQLite rolls back all DDL and data changes; do not catch and continue with a partial schema. Before release, advise users to export or make an app-private copy of the database before a schema-changing release; do not overwrite or restore automatically. Keep SQLite atomic rollback as the primary recovery mechanism, and document that uninstall/device loss is outside local database recovery. Any backup/restore UX remains an explicit future feature and must not be implied by this migration guidance.

### Calculations and rules

- Reuse transaction validation and preserve `FinanceCalculator.summarize()` current-month semantics.
- Analytics accepts inclusive local date bounds and optional type. Daily/weekly/monthly grouping uses `java.time` local calendar boundaries; week starts Monday (Vietnamese locale convention), and monthly comparisons use matching calendar periods. Return income, expense, net, category expense sums, highest categories, series, and prior-period absolute/percentage change. When prior total is zero, percentage is unavailable rather than infinite; show absolute change.
- Total budget spent is all EXPENSE transactions in that month. Category budget spent matches month and canonical category. Remaining = limit - spent. Usage = spent/limit; for zero limit show 0% at zero spend and exceeded state when spend is positive. Warnings activate at >=80% and >=100%, with exceeded taking precedence.
- Goal balance is derived from signed goal movements. Contributions and withdrawals do not enter transaction analytics. Reject withdrawals above balance and all mutations to completed goals; paused goals reject movements. Completion is explicit and does not imply target reached unless validation policy in the feature business layer says so.
- Recurrence computes local occurrence dates deterministically. For monthly/yearly dates absent from a calendar period, clamp that occurrence to its last day while retaining the original anchor day for future periods. Confirm occurrence transactionally: create/lookup unique occurrence, insert a transaction using occurrence date, set resulting transaction id/state, and advance nextDueDate. Idempotency is enforced by unique occurrence identity and transaction linkage. Never materialize future actual transactions.

### Notifications

Use Android local scheduling only, behind a `ReminderScheduler` abstraction. Schedule reminders for the next due occurrence and rebuild from active schedules after reboot/app start as platform constraints permit. Respect notification permission and OS scheduling limits; reminders are best-effort, while SQLite schedule/occurrence data is authoritative. Cancellation follows pause/delete; resume recalculates next due date without backfilling actual transactions. Test scheduler decisions with a fake and include a device-level permission/reboot smoke test. Do not add notification dependencies without necessity.

### Verification strategy

Add pure JUnit tests for analytics ranges/buckets/comparisons, budget math/threshold boundaries, goal movement/status transitions, recurrence date calculation/idempotency decisions, and validation. Add instrumentation tests for every SQLite migration path, transaction preservation, repository CRUD/constraints, atomic recurring confirmation, and persistence after reopening. Activity tests cover filters, module flows, dashboard refresh, notification permission fallback, and recreation. Use deterministic dates/clock injection; do not create fake production data. Run unit tests, instrumentation tests on an emulator/device, and `assembleDebug` for each implementation phase. UI redesign is the final phase after functional integration and all functional/integration tests; apply the shared design system defined above and then run visual, accessibility, and responsive checks.

### Feature dependencies

US5 analytics depends on US1 transaction persistence. US6 expanded budget extends US4 using SharedPreferences only and transaction-derived spend, with no migration. US7 goals follow the v1 preservation test and their migration implementation/test. US8 recurring migration follows successful goal migration testing; occurrence confirmation depends on transaction insert and unique occurrence identity. US9 dashboard integration depends on implementations and tests for US5–US8 and US3 history. UI redesign is last and depends on stable user flows and resource IDs/contracts.

## Summary

Build PocketFlow as a fully offline, single-user Android finance application on the existing Java/XML baseline. Keep simple MVC boundaries: DatabaseHelper owns schema/version/migrations, repositories own CRUD and queries, services own business rules/calculations, and Activities coordinate UI only. SQLite stores transactions, savings goals/movements, and recurring schedules/occurrences. SharedPreferences is the only authoritative store for monthly total/category budgets and the history filter; budget usage is derived from transactions and has no SQLite entity or migration. The product includes transaction entry/edit, history, analytics, budget management, savings goals, recurring schedules, and an integrated dashboard. Apply the Monzo-inspired Premium Fintech redesign only after functional and integration tests pass. Detailed decisions remain in [research.md](research.md), [data-model.md](data-model.md), and [contracts/ui-contract.md](contracts/ui-contract.md).

## Technical Context

**Language/Version**: Java 11 (existing module compile options)
**Primary Dependencies**: Existing AndroidX AppCompat, Material Components, RecyclerView, and ConstraintLayout; Android platform SQLiteOpenHelper, SharedPreferences, DatePickerDialog, and Intent; JUnit and AndroidX instrumentation support for verification
**Storage**: SQLite for transactions, savings goals/movements, and recurring schedules/occurrences; SharedPreferences exclusively for month-keyed total/category budgets and selected history filter
**Testing**: JUnit tests for validators and services; instrumentation tests for sequential migrations, repository persistence/CRUD, Activity behavior/navigation, integration flows, and recreation; emulator/manual acceptance documented in quickstart
**Target Platform**: Native Android; existing minSdk 24, configured targetSdk 37
**Project Type**: Single-module Android mobile application
**Performance Goals**: Ordinary personal-device use; module lists, dashboard summaries, and analytics should respond without perceptible delay for typical personal finance volumes
**Constraints**: Offline core tasks; Native Android Java/XML; preserve package and existing transaction CRUD/FinanceCalculator behavior; no unnecessary dependencies; Vietnamese UI and VND; safe non-destructive SQLite migration; no cloud or bank integrations; recurring occurrences require explicit confirmation
**Scale/Scope**: One user and one device; transaction, history, analytics, budget, savings-goal, recurring-transaction, and integrated-dashboard flows; no specified hard record-count limit

## Constitution Check

**Pre-design gate**: PASS

- Academic Fidelity: the requested assignment features and named screens are represented in the spec and plan.
- Simple MVC Structure: the plan separates models, database, business logic, Activities, adapters, and preferences; Activities coordinate rather than combine SQL, calculations, and list binding.
- Readable Java: Java 11, plain classes, and no unnecessary framework layers are planned.
- Persistent, Validated Data: transactions persist through SQLiteOpenHelper; budgets and filter persist through SharedPreferences; business validation precedes writes and errors are visible.
- Vietnamese Finance Interface: Vietnamese strings, VND formatting, required color direction, and responsive layouts are included.
- Platform constraints: Java/XML, Material Components, RecyclerView, ArrayList, Intent, DatePickerDialog, and version-catalog-managed dependencies are accounted for.

## Project Structure

### Documentation (this feature)

    specs/002-pocketflow-personal-expense-tracker/
    +-- plan.md
    +-- research.md
    +-- data-model.md
    +-- quickstart.md
    +-- contracts/
    ¦   +-- ui-contract.md
    +-- tasks.md                 # Created in the tasks phase

### Source Code (repository root)

    app/src/main/
    +-- java/com/example/pocketflow/
    ¦   +-- model/Transaction.java
    ¦   +-- database/TransactionDatabaseHelper.java
    ¦   +-- business/TransactionValidator.java
    ¦   +-- business/FinanceCalculator.java
    ¦   +-- preferences/FinancePreferences.java
    ¦   +-- adapter/TransactionAdapter.java
    ¦   +-- activity/
    ¦       +-- DashboardActivity.java
    ¦       +-- AddEditTransactionActivity.java
    ¦       +-- TransactionHistoryActivity.java
    +-- res/layout/              # Screen and row layouts
    +-- res/values/              # Vietnamese strings, colors, and themes
    +-- AndroidManifest.xml

    app/src/test/java/com/example/pocketflow/
    app/src/androidTest/java/com/example/pocketflow/

**Structure Decision**: Keep the existing single Android application module and namespace. Use direct, small MVC-oriented packages, with no additional module, repository framework, networking layer, or third-party persistence library. The existing launcher entry will be assigned to DashboardActivity; MainActivity is not part of the target feature structure.

## Phase 0: Research

**Status**: Complete. See [research.md](research.md).

- Reuse the existing project dependency baseline.
- Use local calendar dates and month keys for consistent date filtering and monthly budgets; the budget control edits the current month only.
- Derive all dashboard aggregates from transaction records to avoid stale duplicated totals.
- Keep local persistence, user-visible failures, and validation aligned with the constitution.

## Phase 1: Design & Contracts

**Status**: Complete.

- [Data model](data-model.md): transaction, month budget, filter, validation, and derived summary rules.
- [UI contract](contracts/ui-contract.md): user-visible screen, navigation, empty/error, and action behavior.
- [Quickstart](quickstart.md): build/run and acceptance validation scenarios.

## Constitution Check (Post-design)

**Post-design gate**: PASS

- The data model and UI contract preserve the pre-design separation of responsibilities.
- The selected data stores meet the persistence requirements, including separate budgets by month and the filter across restarts.
- Validation rules are explicit for positive amounts, required fields, category/type compatibility, and non-future dates; failed storage operations must be visible and cannot appear successful.
- No external network or unnecessary architectural layer was added. Existing required UI components and Material Components remain in scope.
- Design artifacts define user-visible behavior without implementing application code. Implementation must proceed in small phases, with the relevant build and tests passing before each phase is reported complete.

## Complexity Tracking

No constitution violations or additional architectural complexity require justification.

