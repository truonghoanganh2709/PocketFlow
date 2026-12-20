# UI Contract: PocketFlow

This contract defines user-visible behavior for the three required Activities. All labels, prompts, validation and storage error messages, empty states, and action text are Vietnamese string resources. Amounts use Vietnamese VND formatting.

## Shared behavior

- Use a consistent dark navy, emerald green, white, and light gray palette.
- Keep controls readable and usable in portrait and landscape orientations and across phone widths.
- Show transaction type clearly in each transaction row.
- Use local navigation with Android Intents. No core screen requires network access.
- On storage failures, show a Vietnamese error and do not claim the save or delete succeeded.

## DashboardActivity

**Purpose**: Summarize the current device-local calendar month.

**Displays**:
- Current month label, income total, expense total, and income-minus-expense balance.
- Current month budget and budget-minus-expenses remaining value; preserve a negative remaining value when over budget.
- Largest current-month expense, or a clear no-expenses state.
- Current-month expenses grouped by category.
- A short recent-transaction list, newest date first, or a clear no-transactions state.

**Actions**:
- Navigate to add a transaction.
- Navigate to complete transaction history.
- Set/update the current month budget only; no separate month picker is provided. Each new month begins with an unset budget until configured. Distinguish unset from configured zero. Reject invalid/negative budget input with visible Vietnamese feedback.
- Refresh displayed calculations after returning from a successful transaction or budget change.

## AddEditTransactionActivity

**Purpose**: Create or edit one transaction.

**Fields**:
- Description.
- Positive amount in VND.
- Income or expense type.
- Category choices appropriate to the selected type.
- Date chosen through DatePickerDialog.

**Actions and outcomes**:
- In add mode, save creates one record. In edit mode, save updates the existing ID.
- Reject empty description, missing amount/type/category/date, non-positive amount, invalid type/category pair, malformed amount, or future date. Explain the issue in Vietnamese and keep stored data unchanged.
- Changing type updates available category choices; an incompatible old category must not be saved.
- Provide a cancel/back path without writing.
- A successful save returns to the prior screen, which refreshes its content.

## TransactionHistoryActivity

**Purpose**: Review and filter the complete record list.

**Displays**:
- All, income, and expense filter choices with Vietnamese visible labels.
- A RecyclerView ordered by date descending.
- A clear empty state when no records match the selected filter.
- Each row’s description, VND amount, type/category, and date.

**Actions and outcomes**:
- Selecting a filter applies it immediately and persists the selection.
- Recreating the Activity or restarting the app restores and applies the last selected filter.
- Selecting a row opens that transaction in edit mode.
- Deletion asks for confirmation. Confirm removes the record and refreshes affected history/dashboard data; cancel leaves the record unchanged.

