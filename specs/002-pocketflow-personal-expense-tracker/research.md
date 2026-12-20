# Research: PocketFlow Personal Expense Tracker

**Date**: 2026-12-20
**Scope**: Resolve planning choices from the clarified specification and current Android project files.

## Decision: Keep the app fully local and use the required platform storage split

- **Decision**: Store transaction records in one SQLite table through `SQLiteOpenHelper`. Store each month’s budget and the chosen history filter in `SharedPreferences`. Use no network service.
- **Rationale**: This matches the feature requirements and constitution, works offline, and gives each data store one clear purpose that is easy to explain.
- **Alternatives considered**: A remote account-backed service or a third-party database layer. Both add dependencies and complexity without serving the stated single-device scope.

## Decision: Use a small MVC-inspired Java package structure

- **Decision**: Keep transaction model, database helper, calculation/validation logic, preference access, Activities, and RecyclerView adapter in distinct packages under the existing application namespace. Have activities coordinate these parts and render results.
- **Rationale**: The constitution explicitly separates these responsibilities and requires business rules to be callable without an Activity. A small number of direct classes is easier to explain than additional repository, dependency-injection, or reactive layers.
- **Alternatives considered**: Putting all SQL and calculations in Activities, which violates the constitution; a larger layered architecture, which is unnecessary for this app.

## Decision: Use calendar month keys for separate budget entries

- **Decision**: Represent each budget preference by a stable year-month key based on the device-local calendar (for example, `2026-12`). Use the current local month to select the dashboard budget. Keep budget storage in `SharedPreferences` as required.
- **Rationale**: A unique month key makes separate month values unambiguous and avoids overwriting prior budgets. The date rule agrees with the spec’s current-month calculations.
- **Alternatives considered**: One global budget value that carries forward. Clarification rejected this in favor of separate month budgets.

## Decision: Compare normalized local dates and derive summaries from transactions

- **Decision**: Treat a transaction date as a local calendar day, reject future days, and determine month membership using year and month. Derive income, expenses, balance, largest expense, and category totals from persisted transaction records rather than storing duplicate summaries.
- **Rationale**: Calendar-day comparison avoids time-zone/time-of-day surprises. Derived summaries cannot drift out of sync after edits or deletes.
- **Alternatives considered**: UTC timestamps and persisted aggregate totals, which introduce conversion and synchronization concerns not required by the feature.

## Decision: Keep accessible, explicit screen states

- **Decision**: Provide Vietnamese labels and validation/error text from string resources, clear empty states, visible type distinction, confirmation before deletion, and layouts that adapt to phone width and orientation.
- **Rationale**: These are direct acceptance and constitution requirements. Native controls and existing Material Components support clear, familiar interaction without adding a UI framework.
- **Alternatives considered**: English labels, implicit deletion, or fixed-width layouts, all of which conflict with requirements.

## Decision: Validate with unit, instrumentation, and manual acceptance scenarios

- **Decision**: Cover transaction CRUD, calculations, validation, filters and persistence, Activity recreation, and UI flows. Use the existing JUnit and AndroidX test dependencies where practical, plus the quickstart scenarios for emulator/manual verification.
- **Rationale**: This maps to the constitution’s required checks and the existing project setup.
- **Alternatives considered**: UI-only checks, which would leave business rules and storage behavior insufficiently covered.

## Project baseline

- The application module targets Java 11 and currently includes AppCompat, Material Components, RecyclerView, ConstraintLayout, JUnit, Espresso, and AndroidX test support.
- The existing application namespace is `com.example.pocketflow`; the current launcher is `MainActivity`. Planning assumes the launcher role will become `DashboardActivity` and the three named feature Activities will be registered in the manifest.
- No unresolved technical unknowns remain for Phase 1. The spec does not set a maximum transaction count or explicit latency target; this plan assumes ordinary personal-device usage and no specialized scale requirement.
