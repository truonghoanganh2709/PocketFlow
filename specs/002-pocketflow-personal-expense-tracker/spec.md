# Feature Specification: PocketFlow – Personal Expense Tracker

**Feature Branch**: `002-pocketflow-personal-expense-tracker`
**Created**: 2026-12-20
**Status**: Draft
**Input**: User description: "Create an offline Android personal finance application for tracking income, expenses, monthly budgets, and transaction history, with a Vietnamese interface and beginner-friendly MVC structure."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Record and manage transactions (Priority: P1)

As a user, I can record income and expenses, correct them later, or remove them so my personal records reflect what happened.

**Why this priority**: Reliable transaction records are the foundation for every total, category summary, and history view.
**Independent Test**: Add an income and expense, edit one, delete the other, and verify the remaining record and its values after reopening the app.

**Acceptance Scenarios**:
1. **Given** the transaction form, **When** I enter a description, positive amount, type, valid category, and date and save, **Then** the transaction is stored and appears in history.
2. **Given** a saved transaction, **When** I edit its details and save, **Then** the existing transaction is updated rather than duplicated.
3. **Given** a saved transaction, **When** I choose to delete it, **Then** the app asks for confirmation; after I confirm, it no longer contributes to totals or appears in history, and if I cancel it remains unchanged.
4. **Given** missing required information or a zero/negative amount, **When** I try to save, **Then** the app shows a Vietnamese validation message and leaves stored data unchanged.

---

### User Story 2 - Review monthly finances (Priority: P1)

As a user, I can open a dashboard and understand this month’s income, expenses, balance, budget position, largest expense, category spending, and recent activity.

**Why this priority**: The dashboard turns entered records into a useful view of current financial activity.
**Independent Test**: Add transactions across current and other months, set a budget, and check that only current-month transactions affect the dashboard and that its summaries match the records.

**Acceptance Scenarios**:
1. **Given** income and expense records dated in the current month, **When** I view the dashboard, **Then** it shows current-month income, expenses, and balance (income minus expenses).
2. **Given** a monthly budget and current-month expenses, **When** I view the dashboard, **Then** remaining budget equals budget minus current-month expenses.
3. **Given** current-month expenses, **When** I view the dashboard, **Then** it shows the largest expense and expense totals grouped by category.
4. **Given** transaction records, **When** I view recent activity, **Then** the most recent transactions are shown first.
5. **Given** no current-month expenses, **When** I view the dashboard, **Then** expense totals, largest expense, and category spending use clear empty/zero states without errors.

---

### User Story 3 - Browse and filter history (Priority: P2)

As a user, I can browse transactions newest first and narrow the list to all records, income, or expenses.

**Why this priority**: Users need to locate and review records, while the category of a record alone may not make its type obvious.
**Independent Test**: Create dated income and expense records, verify newest-first order, choose each filter, and recreate the history screen to verify the selection remains.

**Acceptance Scenarios**:
1. **Given** records with different dates, **When** I open history, **Then** records are ordered by date newest first.
2. **Given** history, **When** I select All, Income, or Expense, **Then** only records matching that selection are shown (or all records for All).
3. **Given** a selected history filter, **When** the screen is recreated or the app is reopened, **Then** the same filter is selected and applied.

---

### User Story 4 - Set a monthly budget (Priority: P2)

As a user, I can set or update a monthly spending budget and see how much remains based on this month’s expenses.

**Why this priority**: Budget tracking provides a simple guardrail for spending without requiring account setup or online services.
**Independent Test**: Set a budget, add current-month expenses, change the budget, and verify the updated remaining amount after restarting the app.

**Acceptance Scenarios**:
1. **Given** the budget control, **When** I enter a valid non-negative budget and save, **Then** it is retained and used for the current month’s remaining-budget calculation.
2. **Given** a budget and current-month expenses exceeding it, **When** I view the dashboard, **Then** the remaining amount is shown as a negative amount (over budget).

### Edge Cases

- No transactions exist, or a selected filter has no matching transactions.
- Records fall on month boundaries, including the first and last day of a month.
- Multiple expenses share the maximum amount; the dashboard can show one of them as the largest expense.
- A record is edited from one type to another; its category must be valid for the chosen type.
- A date or amount is malformed, missing, or out of supported range; the record remains unchanged and a Vietnamese error is shown.
- Local storage cannot complete a read or write; the app remains usable where possible and clearly reports a failed save.
- The budget is unset; the dashboard presents an understandable unset state rather than implying a configured zero budget.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The app MUST let a user create, view, edit, and delete transaction records. Before deletion, it MUST ask for confirmation and provide a way to cancel.
- **FR-002**: Each transaction MUST include an identifier, description, positive amount, income/expense type, category, and date. Future dates MUST NOT be accepted.
- **FR-003**: The app MUST require description, amount, type, category, and date before saving; invalid input MUST be rejected with a visible Vietnamese message and MUST NOT alter stored data.
- **FR-004**: The app MUST offer these income categories: Salary, Bonus, Investment, and Other income.
- **FR-005**: The app MUST offer these expense categories: Food, Transportation, Shopping, Entertainment, Bills, Healthcare, Education, and Other expenses. A saved category MUST correspond to its transaction type.
- **FR-006**: The dashboard MUST show current-calendar-month total income, total expenses, and balance, where balance is income minus expenses.
- **FR-007**: The dashboard MUST show the monthly budget, remaining budget, largest current-month expense, category-grouped current-month expense totals, and recent transactions.
- **FR-008**: The app MUST allow a user to set and update a separate budget for each calendar month and retain all configured monthly budgets after app restart.
- **FR-009**: Remaining budget MUST equal the budget configured for the current calendar month minus current-calendar-month expenses; an over-budget value MUST remain visible as negative.
- **FR-010**: Transaction history MUST show transactions newest date first and provide All, Income, and Expense filters.
- **FR-011**: The selected transaction-history filter MUST remain selected after screen recreation and app restart.
- **FR-012**: Transaction records, monthly budget, and selected filter MUST persist across app restart; storage failures MUST be shown as errors and MUST NOT be reported as successful saves.
- **FR-013**: The interface MUST be Vietnamese, including labels, validation messages, empty states, and navigation; monetary values MUST use Vietnamese VND formatting.
- **FR-014**: The app MUST provide DashboardActivity, AddEditTransactionActivity, and TransactionHistoryActivity screens and allow users to navigate among the relevant tasks.
- **FR-015**: The application MUST operate offline and MUST NOT require a network connection for its core transaction, budget, history, or dashboard tasks.
- **FR-016**: The implementation MUST follow the project constitution: native Android Java/XML, simple MVC separation of Model, Database, Business Logic, Activities, Adapters, and Preferences, with readable, beginner-friendly code.
- **FR-017**: The app MUST use SQLiteOpenHelper for transaction storage, an ArrayList for loaded transaction objects, RecyclerView for transaction history, Intent-based Activity navigation, DatePickerDialog for selecting transaction dates, and String resources for visible text.
- **FR-018**: The app MUST use SharedPreferences for monthly budget and selected filter preferences.
- **FR-019**: Screens MUST remain usable across phone widths and orientations and follow the constitution’s dark navy, emerald green, white, and light gray visual direction.

### Key Entities *(include if data involved)*

- **Transaction**: A user-entered income or expense with a stable identifier, description, positive amount, type, valid category, and date.
- **Monthly budget**: A user-configured spending limit associated with a specific calendar month; current-month expenses determine that month's remaining amount.
- **History filter**: The user's selected view of all transactions, income only, or expenses only.
- **Category summary**: The summed current-month expense amount for each expense category represented in the records.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A user can add a valid transaction, see it in history, and return to the dashboard in under 1 minute.
- **SC-002**: In a check set of at least 20 transactions spanning multiple months, all dashboard totals and category totals match independently calculated expected values.
- **SC-003**: 100% of attempts to save a transaction with a missing required field or a non-positive amount are rejected without changing stored records.
- **SC-004**: After closing and reopening the app, all previously saved transactions, the budget, and the selected history filter are present.
- **SC-005**: Users can correctly distinguish income from expenses and identify current-month budget remaining from the Vietnamese dashboard without external instructions.
- **SC-006**: The transaction history presents records in newest-first date order and its three filters return only the expected records in each check scenario.

## Assumptions

- The app is for one person on one device; accounts, synchronization, exports, recurring transactions, and shared budgets are outside this feature.
- Each calendar month has its own optional budget amount; setting or updating one month budget does not change another month budget.
- Transaction dates use the device’s local calendar date, may be today or earlier, and cannot be in the future. A transaction is in the current month when its date falls within the device-local current calendar month.
- Balance means current-month income minus current-month expenses. Budget remaining means budget minus expenses only.
- A budget may be zero or greater; an unset budget is distinct from a configured zero budget.
- VND display uses Vietnamese locale currency conventions and does not require fractional đồng precision.
- Dates with identical calendar values may appear in any order relative to one another.
- Category names supplied in the assignment are the canonical category concepts; all user-visible category labels are rendered in Vietnamese.

## Clarifications

### Session 2026-12-20

- Q: Should one configured budget carry forward unchanged each month, or should users be able to set a different budget for each month? → A: Users can set a separate budget for each month.
- Q: Should users be able to assign transactions a date in the future? → A: No; transaction dates are limited to today and the past.
- Q: Should the app ask for confirmation before deleting a transaction? → A: Yes; require confirmation and allow cancellation.

