<!--
Sync Impact Report
- Version change: unversioned template → 1.0.0
- Modified principles:
  - [PRINCIPLE_1_NAME] → I. Academic Fidelity
  - [PRINCIPLE_2_NAME] → II. Simple MVC Structure
  - [PRINCIPLE_3_NAME] → III. Readable Java
  - [PRINCIPLE_4_NAME] → IV. Persistent, Validated Data
  - [PRINCIPLE_5_NAME] → V. Vietnamese Finance Interface
- Added sections:
  - Technology and Platform Constraints
  - Development and Verification
- Removed sections: none
- Follow-up TODOs: none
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

### V. Vietnamese Finance Interface

The interface MUST be Vietnamese. The visual design MUST read as a modern,
professional finance app and MUST use dark navy, emerald green, white, and
light gray. Layouts MUST remain usable across phone widths and orientations.
Currency MUST be formatted with the Vietnamese locale and the VND currency.

Rationale: The assignment specifies both the language and the money format
users will check on screen.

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

**Version**: 1.0.0 | **Ratified**: 2026-12-20 | **Last Amended**: 2026-12-20
