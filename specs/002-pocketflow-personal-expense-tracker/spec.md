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

### User Story 5 - Analyze financial activity (Priority: P1)

As a user, I can analyze income, expenses, categories, trends, and period-over-period changes using real saved transactions.

**Independent Test**: Seed a controlled local database with known transactions across daily, weekly, monthly, and prior periods, then verify filter membership, totals, category ranking, trends, comparisons, and empty states.

**Acceptance Scenarios**:
1. Given a date range and optional transaction type, when I request analytics, then totals include only matching SQLite transactions and balance is income minus expense.
2. Given expense records in the selected period, when I view category analysis, then category totals and highest-spending categories match independently calculated values.
3. Given a current period and an available previous period, when I compare them, then the app shows absolute and percentage change and handles a zero previous total without division errors.
4. Given daily, weekly, or monthly grouping, when I change the grouping, then trend buckets use local calendar boundaries and include zero-activity buckets where the display range requires them.

### User Story 6 - Manage budgets (Priority: P1)

As a user, I can manage total and category budgets for individual calendar months and understand usage and warnings.

**Independent Test**: Create and modify month-specific total/category limits, add/edit/delete matching transactions, and verify spent, remaining, percentage, thresholds, and historical month isolation.

**Acceptance Scenarios**:
1. Given valid budget details, when I create, edit, or delete a total or category budget, then only that budget record changes and the result persists offline.
2. Given a budget and matching expenses in its month, when I view it, then spent is the sum of matching expenses, remaining is limit minus spent, and usage is spent divided by limit with defined zero-limit behavior.
3. Given usage reaches 80% or 100%, when I view the budget, then the correct warning is displayed; category budgets count only their category and total budgets count all expenses.
4. Given a later calendar month, when I configure its budget, then prior month budgets remain available unchanged.

### User Story 7 - Track savings goals (Priority: P2)

As a user, I can track goal progress and explicitly record deposits or withdrawals without distorting ordinary income and expense analytics.

**Independent Test**: Create a goal, contribute and withdraw, edit/pause/resume/complete it, and verify balance, progress, statuses, and contribution history while ordinary transaction totals remain unchanged.

**Acceptance Scenarios**:
1. Given valid name and positive target, when I create or edit a goal, then its target, current amount, optional target date, and status persist.
2. Given an active goal, when I contribute or withdraw, then a dated contribution-history entry is recorded, the current amount changes correctly, and invalid negative balances are rejected.
3. Given a paused or completed goal, when I attempt a contribution, then the action is rejected with an explanation; a completed goal is not silently reopened.
4. Given a goal contribution, when I view ordinary transaction analytics, then it is not counted as income or expense unless the user separately records an ordinary transaction.

### User Story 8 - Track recurring transactions (Priority: P2)

As a user, I can schedule recurring income or expenses, see upcoming and due occurrences, and confirm each occurrence before it becomes an actual transaction.

**Independent Test**: Exercise daily, weekly, monthly, and yearly schedules, pause/resume/delete them, verify due dates and reminders, and confirm that only an explicit confirmation creates an actual transaction.

**Acceptance Scenarios**:
1. Given valid recurring details, when I create a schedule, then frequency, start date, optional end date, type, category, amount, and next due date persist.
2. Given a due schedule, when I view upcoming items, then due status is accurate; no future-dated transaction is created automatically.
3. Given a due occurrence, when I confirm payment/receipt, then exactly one transaction with that occurrence date is created and the schedule advances; repeated confirmation cannot duplicate it.
4. Given a paused or deleted schedule, when due processing runs, then it creates no transaction; resuming follows the defined next-occurrence rule.
5. Given notification permission is denied or the device restarts, when reminders are scheduled, then core schedule data remains available and the app gracefully reports or recovers reminder state.

### User Story 9 - Review an integrated dashboard (Priority: P1)

As a user, I can review balance, monthly totals, spending, budgets, savings goals, upcoming recurring items, and recent transactions in one place.

**Independent Test**: With related real local records across all modules, compare every displayed dashboard summary with the underlying module calculations and verify empty states when modules have no records.

**Acceptance Scenarios**:
1. Given saved transactions, when I open the dashboard, then total financial balance and current-month income/expenses agree with FinanceCalculator rules.
2. Given budgets, goals, or schedules, when I open the dashboard, then progress and upcoming items reflect persisted records and refresh after changes.
3. Given any module has no data, when I open the dashboard, then its empty state is clear and no placeholder financial values are presented as user data.

### Further Edge Cases

- Analytics ranges are reversed, cross year boundaries, include no rows, or have zero prior-period totals.
- A budget limit is zero, expense totals exceed a limit, or a transaction is edited/deleted after a budget summary was shown.
- Savings withdrawals exceed saved amount; concurrent UI actions cannot make a goal balance negative.
- Monthly recurring dates fall on days absent from a month (for example the 31st); the recurrence rule clamps to the last day of that month and proceeds using the original day anchor in later months.
- A recurring occurrence is confirmed twice, skipped by a paused interval, or reaches an end date; occurrence identity prevents duplicates.
- Android notification permission is denied, notifications are disabled by the OS, or reboot occurs; notification delivery is best-effort and never controls financial persistence.
- A database upgrade fails partway; SQLite transaction rollback must leave the prior schema and transaction data usable.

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
- **FR-016**: The implementation MUST follow the project constitution: native Android Java/XML and readable, beginner-friendly code. `TransactionDatabaseHelper` MUST own SQLite lifecycle, schema, version, and migrations; repositories MUST own CRUD and queries; services MUST own business rules and calculations; Activities MUST own UI and user interaction; adapters and preferences MUST remain separate concerns.
- **FR-017**: The app MUST use SQLiteOpenHelper for transaction storage, an ArrayList for loaded transaction objects, RecyclerView for transaction history, Intent-based Activity navigation, DatePickerDialog for selecting transaction dates, and String resources for visible text.
- **FR-018**: The app MUST use SharedPreferences for monthly budget and selected filter preferences.
- **FR-019**: Screens MUST use the constitution’s original Premium Fintech Light Mode direction: white/very light gray surfaces, coral/pink brand accent, deep navy primary text, neutral gray secondary text, and green/red/amber semantic financial states. Typography, spacing, cards, charts, navigation, and interaction states MUST remain consistent, accessible, and responsive across phone widths and orientations. The design MUST NOT copy Monzo branding or reduce financial data readability.
- **FR-020**: Analytics MUST support daily, weekly, and monthly periods, date-range and transaction-type filters, category totals/ranking, spending trends, previous-period comparisons, and empty/zero-denominator states using persisted transactions only.
- **FR-021**: Budgets MUST support monthly total and category-specific limits with create, edit, delete, spent, remaining, usage percentage, and configurable warning thresholds (default 80% and exceeded at 100%); SharedPreferences MUST be the sole authoritative budget store and historical month values MUST remain preserved.
- **FR-022**: Savings goals MUST support create, edit, pause, resume, complete, positive target amounts, current saved amount, optional target date, contribution/withdrawal history, and progress. Goal movements MUST NOT silently become ordinary transactions.
- **FR-023**: Recurring schedules MUST support income/expense, daily/weekly/monthly/yearly frequency, start and optional end date, upcoming/due state, pause/resume/delete, reminders, and explicit occurrence confirmation. The app MUST NOT automatically create future-dated transactions.
- **FR-024**: Confirming a recurring occurrence MUST atomically create at most one actual transaction dated for that occurrence and advance schedule state; retry/repeated taps MUST NOT duplicate it.
- **FR-025**: Dashboard MUST integrate persisted balance, monthly totals, spending overview, budget progress, savings goal progress, upcoming recurring occurrences, and recent transactions, with truthful empty states.
- **FR-026**: New SQLite schema versions for savings goals and recurring schedules MUST use ordered, transactional, non-destructive migrations; existing transaction rows and CRUD semantics MUST be preserved. Budgets MUST NOT use SQLite. Destructive table drops are prohibited.
- **FR-027**: Notification delivery is best-effort and local; denial/unavailability MUST NOT block core schedule access or transaction persistence.
- **FR-028**: New module input MUST be validated before persistence; storage errors MUST be surfaced without reporting a successful operation.

### Key Entities *(include if data involved)*

- **Transaction**: A user-entered income or expense with a stable identifier, description, positive amount, type, valid category, and date.
- **Monthly budget**: A user-configured spending limit associated with a specific calendar month; current-month expenses determine that month's remaining amount.
- **History filter**: The user's selected view of all transactions, income only, or expenses only.
- **Category summary**: The summed current-month expense amount for each expense category represented in the records.
- **Budget preference**: A month-keyed total or category-specific spending limit stored only in SharedPreferences; spent and remaining are derived from matching SQLite expenses.
- **Savings goal**: A named target with target amount, current saved amount, optional target date, lifecycle status, and dated contribution/withdrawal history.
- **Goal movement**: A positive deposit or withdrawal linked to a savings goal, separate from ordinary transactions.
- **Recurring schedule**: A local template for an income or expense with recurrence rule, date bounds, lifecycle status, and next due occurrence.
- **Recurring occurrence**: A uniquely identified due instance; only explicit confirmation creates its actual transaction.
- **Analytics result**: Derived period totals, grouped series, category rankings, and comparison values; never a separately authoritative stored total.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A user can add a valid transaction, see it in history, and return to the dashboard in under 1 minute.
- **SC-002**: In a check set of at least 20 transactions spanning multiple months, all dashboard totals and category totals match independently calculated expected values.
- **SC-003**: 100% of attempts to save a transaction with a missing required field or a non-positive amount are rejected without changing stored records.
- **SC-004**: After closing and reopening the app, all previously saved transactions, the budget, and the selected history filter are present.
- **SC-005**: Users can correctly distinguish income from expenses and identify current-month budget remaining from the Vietnamese dashboard without external instructions.
- **SC-006**: The transaction history presents records in newest-first date order and its three filters return only the expected records in each check scenario.

## Assumptions

- The app is for one person on one device; accounts, synchronization, exports, and shared budgets are outside this feature. Recurring transactions are in scope as defined by User Story 8.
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

