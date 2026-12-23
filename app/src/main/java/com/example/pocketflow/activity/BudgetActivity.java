package com.example.pocketflow.activity;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.pocketflow.R;
import com.example.pocketflow.business.BudgetService;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.preferences.FinancePreferences;
import com.example.pocketflow.repository.TransactionRepository;
import java.text.NumberFormat;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Locale;

/** Edits current-month total and category limits stored in FinancePreferences. */
public class BudgetActivity extends AppCompatActivity {
    private static final String[] CATEGORY_KEYS = {"Food", "Transportation", "Shopping", "Entertainment",
            "Bills", "Healthcare", "Education", "Other expenses"};
    private FinancePreferences preferences;
    private TransactionRepository repository;
    private YearMonth month;
    private EditText totalInput, categoryInput;
    private TextView totalStatus, categoryStatus, message, totalThresholdLabel, categoryThresholdLabel;
    private Spinner categorySpinner;
    private SeekBar totalThreshold, categoryThreshold;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_budget);
        month = YearMonth.now();
        preferences = new FinancePreferences(this);
        repository = new TransactionRepository(this);
        totalInput = findViewById(R.id.budgetTotalInput);
        categoryInput = findViewById(R.id.budgetCategoryInput);
        totalStatus = findViewById(R.id.budgetTotalStatus);
        categoryStatus = findViewById(R.id.budgetCategoryStatus);
        message = findViewById(R.id.budgetMessage);
        totalThresholdLabel = findViewById(R.id.budgetThresholdLabel);
        categoryThresholdLabel = findViewById(R.id.budgetCategoryThresholdLabel);
        categorySpinner = findViewById(R.id.budgetCategory);
        totalThreshold = findViewById(R.id.budgetThreshold);
        categoryThreshold = findViewById(R.id.budgetCategoryThreshold);
        categorySpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                getResources().getStringArray(R.array.expense_categories)));
        ((TextView) findViewById(R.id.budgetMonth)).setText(month.toString());
        findViewById(R.id.budgetBack).setOnClickListener(v -> finish());
        totalThreshold.setOnSeekBarChangeListener(listener(totalThresholdLabel));
        categoryThreshold.setOnSeekBarChangeListener(listener(categoryThresholdLabel));
        categorySpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> p, View v, int position, long id) { refresh(); }
            @Override public void onNothingSelected(android.widget.AdapterView<?> p) { }
        });
        findViewById(R.id.saveTotalBudget).setOnClickListener(v -> saveTotal());
        findViewById(R.id.deleteTotalBudget).setOnClickListener(v -> {
            if (preferences.clearMonthlyBudget(month.toString())) { totalInput.setText(""); showSaved(); refresh(); }
        });
        findViewById(R.id.saveCategoryBudget).setOnClickListener(v -> saveCategory());
        findViewById(R.id.deleteCategoryBudget).setOnClickListener(v -> {
            if (preferences.clearMonthlyCategoryBudget(month.toString(), selectedCategory())) {
                categoryInput.setText(""); showSaved(); refresh();
            }
        });
        refresh();
    }

    private SeekBar.OnSeekBarChangeListener listener(TextView label) {
        return new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean user) {
                label.setText(getString(R.string.budget_warning_threshold, progress + 1));
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { }
        };
    }

    private String selectedCategory() { return CATEGORY_KEYS[Math.max(0, categorySpinner.getSelectedItemPosition())]; }

    private void saveTotal() {
        Long amount = parse(totalInput);
        if (amount == null) { totalInput.setError(getString(R.string.budget_error_invalid)); return; }
        if (preferences.setMonthlyBudget(month, amount)
                && preferences.setBudgetWarningThreshold(month.toString(), null, totalThreshold.getProgress() + 1)) {
            showSaved(); refresh();
        } else showError();
    }

    private void saveCategory() {
        Long amount = parse(categoryInput);
        if (amount == null) { categoryInput.setError(getString(R.string.budget_error_invalid)); return; }
        if (preferences.setMonthlyCategoryBudget(month, selectedCategory(), amount)
                && preferences.setBudgetWarningThreshold(month.toString(), selectedCategory(), categoryThreshold.getProgress() + 1)) {
            showSaved(); refresh();
        } else showError();
    }

    private Long parse(EditText field) {
        try { long value = Long.parseLong(field.getText().toString().trim()); return value >= 0 ? value : null; }
        catch (NumberFormatException invalid) { return null; }
    }

    private void refresh() {
        String key = month.toString();
        Long total = preferences.getMonthlyBudget(month);
        totalInput.setText(total == null ? "" : String.valueOf(total));
        int totalValue = preferences.getBudgetWarningThreshold(key, null);
        totalThreshold.setProgress(totalValue - 1);
        totalThresholdLabel.setText(getString(R.string.budget_warning_threshold, totalValue));
        String category = selectedCategory();
        Long categoryLimit = preferences.getMonthlyCategoryBudget(month, category);
        categoryInput.setText(categoryLimit == null ? "" : String.valueOf(categoryLimit));
        int categoryValue = preferences.getBudgetWarningThreshold(key, category);
        categoryThreshold.setProgress(categoryValue - 1);
        categoryThresholdLabel.setText(getString(R.string.budget_warning_threshold, categoryValue));
        ArrayList<Transaction> rows = repository.getAll();
        BudgetService service = new BudgetService(preferences);
        totalStatus.setText(statusText(service.total(month, rows)));
        categoryStatus.setText(statusText(service.category(month, category, rows)));
        findViewById(R.id.deleteTotalBudget).setEnabled(total != null);
        findViewById(R.id.deleteCategoryBudget).setEnabled(categoryLimit != null);
    }

    private String statusText(BudgetService.Status status) {
        if (!status.isConfigured()) return getString(R.string.budget_unset);
        NumberFormat money = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
        money.setMaximumFractionDigits(0);
        return getString(R.string.budget_status, money.format(status.getSpent()),
                money.format(status.getRemaining()), status.getAlert().name());
    }

    private void showSaved() { Toast.makeText(this, R.string.budget_saved, Toast.LENGTH_SHORT).show(); }
    private void showError() { message.setText(R.string.storage_error); }

    @Override protected void onDestroy() {
        repository.close();
        super.onDestroy();
    }
}
