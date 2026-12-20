# Implementation Plan: PocketFlow – Personal Expense Tracker

**Branch**: 002-pocketflow-personal-expense-tracker | **Date**: 2026-12-20 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from specs/002-pocketflow-personal-expense-tracker/spec.md

## Summary

Build a fully offline, single-user Android finance tracker using the project’s Java/XML baseline. Separate transaction persistence, finance calculations and validation, preference access, screens, and history binding into small MVC-style classes. SQLite holds transactions; SharedPreferences holds a distinct optional budget per calendar month and the selected history filter. Three Activities provide the dashboard, transaction entry/edit, and filterable history. Detailed decisions are in [research.md](research.md), [data-model.md](data-model.md), and [contracts/ui-contract.md](contracts/ui-contract.md).

## Technical Context

**Language/Version**: Java 11 (existing module compile options)
**Primary Dependencies**: Existing AndroidX AppCompat, Material Components, RecyclerView, and ConstraintLayout; Android platform SQLiteOpenHelper, SharedPreferences, DatePickerDialog, and Intent; JUnit and AndroidX instrumentation support for verification
**Storage**: Local SQLite transaction table; SharedPreferences for month-keyed budgets and selected history filter
**Testing**: JUnit unit tests for validation/calculations/preferences where feasible; Android instrumentation tests for SQLite, Activity recreation/navigation, and UI flows; emulator/manual checks documented in quickstart
**Target Platform**: Native Android; existing minSdk 24, configured targetSdk 37
**Project Type**: Single-module Android mobile application
**Performance Goals**: Ordinary personal-device use; dashboard and history should respond without perceptible delay for typical personal transaction volumes
**Constraints**: Offline core tasks; Java and XML; no added dependencies unless required by the constitution; all visible text in Vietnamese; VND presentation; future transaction dates rejected; per-month budgets; user confirmation before deletion
**Scale/Scope**: One user and one device; three feature Activities; transaction history and dashboard summaries for personal use; no specified hard record-count limit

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
    ├── plan.md
    ├── research.md
    ├── data-model.md
    ├── quickstart.md
    ├── contracts/
    │   └── ui-contract.md
    └── tasks.md                 # Created in the tasks phase

### Source Code (repository root)

    app/src/main/
    ├── java/com/example/pocketflow/
    │   ├── model/Transaction.java
    │   ├── database/TransactionDatabaseHelper.java
    │   ├── business/TransactionValidator.java
    │   ├── business/FinanceCalculator.java
    │   ├── preferences/FinancePreferences.java
    │   ├── adapter/TransactionAdapter.java
    │   └── activity/
    │       ├── DashboardActivity.java
    │       ├── AddEditTransactionActivity.java
    │       └── TransactionHistoryActivity.java
    ├── res/layout/              # Screen and row layouts
    ├── res/values/              # Vietnamese strings, colors, and themes
    └── AndroidManifest.xml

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

