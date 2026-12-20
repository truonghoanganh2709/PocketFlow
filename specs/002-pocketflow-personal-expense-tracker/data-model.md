# Data Model: PocketFlow – Personal Expense Tracker

## Transaction

A single recorded income or expense.

| Field | Planned representation | Rules |
|---|---|---|
| id | SQLite integer primary key; Java long | Generated for a new record; stable when editing |
| description | SQLite text; Java String | Required; trimmed value must not be empty |
| amount | SQLite integer VND; Java long | Required and greater than zero; VND is shown without fractional đồng |
| type | Text enum value: INCOME or EXPENSE | Required |
| category | Text | Required and must belong to the selected type’s category set |
| date | ISO local date text, yyyy-MM-dd | Required; local day must not be after today |

**Relationships**: No user/account relationship in the single-user local app. Category is a controlled value tied to type rather than a separate user-managed entity.

**Lifecycle**: A valid form creates a row. Editing updates the same row ID. Deletion first requires confirmation; cancellation changes nothing, confirmation removes the row. Any failed write is surfaced as an error and is not represented as success.

**Category sets**:

- Income: Salary, Bonus, Investment, Other income.
- Expense: Food, Transportation, Shopping, Entertainment, Bills, Healthcare, Education, Other expenses.
- All user-facing labels for these concepts must be Vietnamese string resources.

## Monthly Budget

An optional zero-or-greater spending limit for one calendar month.

| Field | Planned representation | Rules |
|---|---|---|
| monthKey | SharedPreferences key suffix, yyyy-MM in device-local calendar | Identifies one calendar month; current month is selected for dashboard |
| amount | SharedPreferences integer VND | Zero or greater; a missing key means unset, which differs from configured zero |

Each month is stored independently. The dashboard budget control creates or updates the budget for the current month only; it does not offer a separate month picker. As time advances, the new current month has its own unset budget until configured. Updating one month cannot affect another month. Remaining budget is configured budget for current month minus current-month expense sum; negative values remain negative.

## History Filter

A preference with one of three stable values: ALL, INCOME, or EXPENSE. It defaults to ALL on first use and persists after Activity recreation and process restart. The value controls which rows are shown and the selected filter control.

## Derived Dashboard Summary

Derived from transactions whose local date falls in the current device-local calendar month:

- Income total: sum of amount for INCOME records.
- Expense total: sum of amount for EXPENSE records.
- Balance: income total minus expense total.
- Largest expense: one current-month expense with maximum amount; absent if no expense exists.
- Category totals: sum of current-month expenses grouped by category.
- Recent transactions: records ordered by date descending; equal dates may appear in any order.

No aggregate is persisted, so create/edit/delete changes are reflected in the next calculation without maintaining duplicate totals.

## Validation and Persistence Boundaries

- Validate all required values, amount greater than zero, valid type/category pairing, and date no later than the current local day before database writes.
- Validate monthly budget as an integer VND amount greater than or equal to zero before preference update.
- Invalid input leaves existing stored state unchanged and displays a Vietnamese message.
- Catch database failures; a failed write must not crash the Activity or appear successful.
- The database contains a transactions table with the six required columns: ID, description, amount, type, category, and date.

