<!--
Sync Impact Report
- Version change: 1.0.0 → 2.0.0
- Modified principles:
  - V. Vietnamese Finance Interface → V. Vietnamese Premium Fintech Interface
- Added sections: none
- Removed sections: none
- Reason: Replace the obsolete dark navy/emerald visual mandate with the user-approved
  light-mode coral/pink Premium Fintech direction while preserving Vietnamese usability,
  VND readability, accessibility, and responsive behavior.
- Follow-up TODOs: none. Feature documents and redesign tasks are synchronized; no code
  implementation is included in this amendment.
-->

# PocketFlow Constitution

PocketFlow is a native Android personal expense tracker. This constitution
governs how the app is structured, written, stored, tested, and demonstrated.

## Core Principles

### I. Academic Fidelity

The implementation MUST satisfy every requirement of the university assignment.
The design MUST stay simple enough for a student to explain during project
demonstration: each class, screen, and data store MUST have a purpose the
author can describe without relying on hidden framework magic.

Rationale: The assignment is graded on both correctness and the student's
ability to explain the work.

### II. Simple MVC Structure

The app MUST use a simple MVC-inspired architecture. These concerns MUST live
in separate types:

- Models
- Database
- Business logic
- Activities
- Adapters
- Preferences

An Activity MUST NOT own SQL, budget math, and list binding in one class.
Business rules MUST be callable without launching an Activity.

Rationale: A small, named split keeps the assignment explainable and lets
CRUD, filters, and calculations be tested without the UI.

### III. Readable Java

All application code MUST be written in Java and MUST follow Java naming
conventions. Names of variables, methods, and types MUST state their role.
Code MUST stay simple and readable. Extra layers, patterns, or libraries MUST
NOT be added unless a stated requirement needs them.

Rationale: Reviewers and the student demonstrator must be able to read the
code in one pass.

### IV. Persistent, Validated Data

Every user input MUST be validated before it changes stored data. Invalid
input MUST be rejected with a visible message and MUST leave stored data
unchanged.

SQLite MUST store all transactions through `SQLiteOpenHelper`. An `ArrayList`
MUST hold the in-memory `Transaction` objects loaded from that database.
`SharedPreferences` MUST store the monthly budget and the selected filter.
Transactions, budget, and filter MUST still be present after the process is
killed and the app is opened again.

Database failures MUST be caught. A failed write MUST NOT be reported as
success, MUST NOT crash the Activity, and MUST surface an error the user can
see.

Rationale: Expense data is useless if a restart drops it or a bad write looks
successful.

### V. Vietnamese Premium Fintech Interface

The interface MUST use Vietnamese and present money in VND using Vietnamese
locale conventions. The visual identity MUST be modern, clean, minimal, friendly,
and professional, with Light Mode as the default. White and very light gray MUST
form the primary surfaces; deep navy MUST be used for important text; coral/pink
MUST be the primary brand accent. Green, red, and amber MUST retain their
financial meanings for positive, negative, and warning states respectively.
Coral/pink MUST NOT replace those semantic financial colors.

Typography MUST provide a clear hierarchy and readable Vietnamese text. Balances,
income, expenses, and budgets MUST be easy to read and compare. Cards, corner
radii, spacing, navigation, charts, buttons, and inputs MUST use a consistent
visual system. Charts MUST remain legible on light surfaces. Interactive controls
MUST expose clear pressed, selected, disabled, and error states and usable touch
targets. Contrast MUST support accessibility. Motion MUST be restrained; gradients,
animation, and decoration MUST NOT obscure financial information.

The design MUST NOT copy Monzo logos, wordmarks, proprietary assets, or distinctive
brand identity. Screens MUST avoid excessive cards and color. Visual styling MUST
not confuse income, expense, budget, and savings information or reduce data
readability. Layouts MUST remain usable across supported phone widths and
orientations.

Rationale: PocketFlow uses a Premium Fintech visual direction inspired by common
product patterns while keeping original branding, clear financial semantics,
Vietnamese usability, and accessible data presentation.

## Technology and Platform Constraints

The app MUST be a native Android application using:

- Java
- XML layouts
- SQLite through `SQLiteOpenHelper`
- `SharedPreferences`
- `ArrayList`
- `RecyclerView`
- Material Components

These platform APIs MUST be used for the jobs named here:

- `Intent` for Activity navigation
- `DatePickerDialog` for choosing a transaction date
- `SharedPreferences` for the monthly budget and the selected filter
- `SQLiteOpenHelper` for creating and accessing the transaction database

Dependencies MUST be added only when one of the constraints above requires
them. Versions MUST be declared in the Gradle version catalog.

## Development and Verification

Work MUST follow this order:

1. Read the feature specification before changing code.
2. Implement one small phase at a time.
3. Leave files outside that phase unchanged.
4. Build the app and run the relevant tests before starting the next phase.
5. Report a phase as done only after that build and those tests have passed.

Tests MUST cover:

- Create, read, update, and delete of transactions
- Calculations that depend on those transactions
- Filters, including the filter stored in `SharedPreferences`
- Rejection of invalid input
- Persistence of SQLite data and preferences across process restart
- Activity recreation (configuration change) without losing in-progress or
  stored state

A feature is complete only when these checks pass for the behavior that
feature adds or changes.

## Governance

This constitution overrides conflicting local habits and starter-template
defaults. Specs, plans, tasks, and code reviews MUST check compliance with
these principles before work is accepted.

Amendments MUST be made in `.specify/memory/constitution.md`, MUST include a
Sync Impact Report for human review, and MUST bump the version:

- MAJOR: a principle is removed or redefined so existing plans no longer comply
- MINOR: a principle or section is added or materially expanded
- PATCH: wording is clarified without changing obligations

The ratification date stays on the first adopted version. The last-amended
date changes on every amendment. Complexity beyond this constitution MUST be
justified in the spec or plan that introduces it.

**Version**: 2.0.0 | **Ratified**: 2026-12-20 | **Last Amended**: 2026-12-22
