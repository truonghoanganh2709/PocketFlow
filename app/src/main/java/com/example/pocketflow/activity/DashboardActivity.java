package com.example.pocketflow.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.example.pocketflow.R;
import com.example.pocketflow.business.FinanceCalculator;
import com.example.pocketflow.database.TransactionDatabaseHelper;
import com.example.pocketflow.model.Transaction;
import java.text.NumberFormat;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;

public class DashboardActivity extends AppCompatActivity {
    private TransactionDatabaseHelper database;
    private LinearLayout transactionList;
    private LinearLayout categoryList;
    private TextView transactionEmpty;
    private TextView categoryEmpty;
    private TextView largestExpense;
    private TextView incomeTotal;
    private TextView expenseTotal;
    private TextView balanceTotal;
    private ActivityResultLauncher<Intent> transactionEditor;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_dashboard);
        database = new TransactionDatabaseHelper(this);
        transactionList = findViewById(R.id.transactionList);
        transactionEmpty = findViewById(R.id.emptyText);
        categoryList = findViewById(R.id.categoryBreakdownList);
        categoryEmpty = findViewById(R.id.categoryEmptyText);
        largestExpense = findViewById(R.id.largestExpenseText);
        incomeTotal = findViewById(R.id.incomeTotal);
        expenseTotal = findViewById(R.id.expenseTotal);
        balanceTotal = findViewById(R.id.balanceTotal);

        transactionEditor = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == RESULT_OK) renderDashboard();
        });
        findViewById(R.id.addButton).setOnClickListener(v -> openTransactionEditor(-1));
    }

    @Override protected void onResume() {
        super.onResume();
        renderDashboard();
    }

    private void renderDashboard() {
        try {
            ArrayList<Transaction> transactions = database.getAll();
            FinanceCalculator.MonthlySummary summary = FinanceCalculator.summarize(transactions, YearMonth.now());
            NumberFormat money = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
            money.setMaximumFractionDigits(0);

            incomeTotal.setText(money.format(summary.getIncomeTotal()));
            expenseTotal.setText(money.format(summary.getExpenseTotal()));
            balanceTotal.setText(money.format(summary.getBalance()));
            renderLargestExpense(summary.getLargestExpense(), money);
            renderCategories(summary.getExpenseTotalsByCategory(), money);
            renderRecentTransactions(FinanceCalculator.newestFirst(transactions), money);
        } catch (RuntimeException exception) {
            transactionList.removeAllViews();
            transactionList.setVisibility(View.GONE);
            transactionEmpty.setText(R.string.storage_error);
            transactionEmpty.setVisibility(View.VISIBLE);
            categoryList.removeAllViews();
            categoryList.setVisibility(View.GONE);
            categoryEmpty.setText(R.string.storage_error);
            categoryEmpty.setVisibility(View.VISIBLE);
            largestExpense.setText(R.string.storage_error);
        }
    }

    private void renderLargestExpense(Transaction transaction, NumberFormat money) {
        if (transaction == null) {
            largestExpense.setText(R.string.no_expenses_this_month);
            return;
        }
        largestExpense.setText(getString(R.string.largest_expense_value,
                transaction.getDescription(), money.format(transaction.getAmount())));
    }

    private void renderCategories(Map<String, Long> totals, NumberFormat money) {
        categoryList.removeAllViews();
        boolean hasCategories = !totals.isEmpty();
        categoryEmpty.setVisibility(hasCategories ? View.GONE : View.VISIBLE);
        categoryList.setVisibility(hasCategories ? View.VISIBLE : View.GONE);
        for (Map.Entry<String, Long> entry : totals.entrySet()) {
            TextView row = new TextView(this);
            row.setText(getString(R.string.category_total_value,
                    localizedCategory(entry.getKey()), money.format(entry.getValue())));
            row.setTextColor(getColor(R.color.navy));
            row.setTextSize(15);
            row.setPadding(dp(16), dp(14), dp(16), dp(14));
            row.setBackground(ContextCompat.getDrawable(this, R.drawable.bg_transaction_card));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
            params.bottomMargin = dp(8);
            categoryList.addView(row, params);
        }
    }

    private void renderRecentTransactions(ArrayList<Transaction> transactions, NumberFormat money) {
        transactionList.removeAllViews();
        boolean hasTransactions = !transactions.isEmpty();
        transactionEmpty.setVisibility(hasTransactions ? View.GONE : View.VISIBLE);
        transactionList.setVisibility(hasTransactions ? View.VISIBLE : View.GONE);
        int count = Math.min(5, transactions.size());
        for (int i = 0; i < count; i++) {
            Transaction transaction = transactions.get(i);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(16), dp(14), dp(16), dp(14));
            card.setBackground(ContextCompat.getDrawable(this, R.drawable.bg_transaction_card));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
            params.bottomMargin = dp(10);
            card.setLayoutParams(params);

            TextView description = new TextView(this);
            description.setText(transaction.getDescription());
            description.setTextColor(getColor(R.color.navy));
            description.setTextSize(16);
            description.setTypeface(null, 1);

            TextView detail = new TextView(this);
            detail.setText(getString(R.string.transaction_summary_detail,
                    localizedCategory(transaction.getCategory()), transaction.getDate()));
            detail.setTextColor(getColor(R.color.muted));
            detail.setTextSize(13);
            detail.setPadding(0, dp(4), 0, dp(6));

            TextView amount = new TextView(this);
            boolean isIncome = "INCOME".equals(transaction.getType());
            amount.setText((isIncome ? "+ " : "− ") + money.format(transaction.getAmount()));
            amount.setTextColor(getColor(isIncome ? R.color.emerald : R.color.navy));
            amount.setTextSize(15);
            amount.setTypeface(null, 1);

            card.addView(description);
            card.addView(detail);
            card.addView(amount);
            card.setOnClickListener(v -> openTransactionEditor(transaction.getId()));
            transactionList.addView(card);
        }
    }

    private String localizedCategory(String category) {
        String[] values;
        String[] keys;
        if ("Salary".equals(category) || "Bonus".equals(category)
                || "Investment".equals(category) || "Other income".equals(category)) {
            keys = new String[]{"Salary", "Bonus", "Investment", "Other income"};
            values = getResources().getStringArray(R.array.income_categories);
        } else {
            keys = new String[]{"Food", "Transportation", "Shopping", "Entertainment", "Bills", "Healthcare", "Education", "Other expenses"};
            values = getResources().getStringArray(R.array.expense_categories);
        }
        for (int i = 0; i < keys.length; i++) {
            if (keys[i].equals(category)) return values[i];
        }
        return category;
    }

    private void openTransactionEditor(long transactionId) {
        Intent intent = new Intent(this, AddEditTransactionActivity.class);
        if (transactionId >= 0) intent.putExtra(AddEditTransactionActivity.EXTRA_TRANSACTION_ID, transactionId);
        transactionEditor.launch(intent);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override protected void onDestroy() {
        database.close();
        super.onDestroy();
    }
}
