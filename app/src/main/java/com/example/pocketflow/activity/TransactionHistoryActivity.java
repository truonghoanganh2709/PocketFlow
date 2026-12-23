package com.example.pocketflow.activity;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.pocketflow.R;
import com.example.pocketflow.adapter.TransactionAdapter;
import com.example.pocketflow.business.FinanceCalculator;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.preferences.FinancePreferences;
import com.example.pocketflow.repository.TransactionRepository;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import java.util.ArrayList;

/** Displays all transactions newest first with a persisted type filter. */
public class TransactionHistoryActivity extends AppCompatActivity {
    private TransactionRepository transactions;
    private FinancePreferences preferences;
    private TransactionAdapter adapter;
    private MaterialButtonToggleGroup filterGroup;
    private MaterialButton filterAllButton;
    private MaterialButton filterIncomeButton;
    private MaterialButton filterExpenseButton;
    private RecyclerView recyclerView;
    private TextView emptyText;
    private ActivityResultLauncher<Intent> transactionEditor;
    private String selectedFilter = FinancePreferences.FILTER_ALL;
    private boolean syncingFilterControls;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_history);

        transactions = new TransactionRepository(this);
        preferences = new FinancePreferences(this);
        filterGroup = findViewById(R.id.historyFilterGroup);
        filterAllButton = findViewById(R.id.filterAllButton);
        filterIncomeButton = findViewById(R.id.filterIncomeButton);
        filterExpenseButton = findViewById(R.id.filterExpenseButton);
        recyclerView = findViewById(R.id.historyRecyclerView);
        emptyText = findViewById(R.id.historyEmptyText);

        adapter = new TransactionAdapter(this::openTransactionEditor);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        findViewById(R.id.backButton).setOnClickListener(v -> finish());

        transactionEditor = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        setResult(RESULT_OK);
                        loadAndRenderTransactions();
                    }
                }
        );

        selectedFilter = preferences.getHistoryFilter();
        syncFilterButtons(selectedFilter);

        filterGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked || syncingFilterControls) {
                return;
            }
            String nextFilter = filterForButtonId(checkedId);
            if (!preferences.setHistoryFilter(nextFilter)) {
                Toast.makeText(this, R.string.storage_error, Toast.LENGTH_LONG).show();
                syncFilterButtons(selectedFilter);
                return;
            }
            selectedFilter = nextFilter;
            updateFilterButtonStyles(selectedFilter);
            loadAndRenderTransactions();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        selectedFilter = preferences.getHistoryFilter();
        syncFilterButtons(selectedFilter);
        loadAndRenderTransactions();
    }

    private void syncFilterButtons(String filter) {
        syncingFilterControls = true;
        try {
            filterGroup.check(buttonIdForFilter(filter));
            updateFilterButtonStyles(filter);
        } finally {
            syncingFilterControls = false;
        }
    }

    private void updateFilterButtonStyles(String activeFilter) {
        applyFilterStyle(filterAllButton, FinancePreferences.FILTER_ALL.equals(activeFilter));
        applyFilterStyle(filterIncomeButton, FinancePreferences.FILTER_INCOME.equals(activeFilter));
        applyFilterStyle(filterExpenseButton, FinancePreferences.FILTER_EXPENSE.equals(activeFilter));
    }

    private void applyFilterStyle(MaterialButton button, boolean selected) {
        int bgColor = ContextCompat.getColor(this, selected ? R.color.emerald : R.color.white);
        int textColor = ContextCompat.getColor(this, selected ? R.color.white : R.color.navy);
        int strokeColor = ContextCompat.getColor(this, selected ? R.color.emerald : R.color.border);
        button.setBackgroundTintList(ColorStateList.valueOf(bgColor));
        button.setTextColor(textColor);
        button.setStrokeColor(ColorStateList.valueOf(strokeColor));
    }

    private void loadAndRenderTransactions() {
        try {
            ArrayList<Transaction> ordered = FinanceCalculator.newestFirst(transactions.getAll());
            ArrayList<Transaction> filtered = FinanceCalculator.filterByType(ordered, selectedFilter);
            adapter.submitTransactions(filtered);
            if (filtered.isEmpty()) {
                emptyText.setText(emptyMessageForFilter(selectedFilter));
                emptyText.setVisibility(View.VISIBLE);
                recyclerView.setVisibility(View.GONE);
            } else {
                emptyText.setVisibility(View.GONE);
                recyclerView.setVisibility(View.VISIBLE);
            }
        } catch (RuntimeException exception) {
            adapter.submitTransactions(new ArrayList<>());
            recyclerView.setVisibility(View.GONE);
            emptyText.setText(R.string.history_load_error);
            emptyText.setVisibility(View.VISIBLE);
        }
    }

    private int emptyMessageForFilter(String filter) {
        if (FinancePreferences.FILTER_INCOME.equals(filter)) {
            return R.string.history_empty_income;
        }
        if (FinancePreferences.FILTER_EXPENSE.equals(filter)) {
            return R.string.history_empty_expense;
        }
        return R.string.history_empty_all;
    }

    private String filterForButtonId(int buttonId) {
        if (buttonId == R.id.filterIncomeButton) {
            return FinancePreferences.FILTER_INCOME;
        }
        if (buttonId == R.id.filterExpenseButton) {
            return FinancePreferences.FILTER_EXPENSE;
        }
        return FinancePreferences.FILTER_ALL;
    }

    private int buttonIdForFilter(String filter) {
        if (FinancePreferences.FILTER_INCOME.equals(filter)) {
            return R.id.filterIncomeButton;
        }
        if (FinancePreferences.FILTER_EXPENSE.equals(filter)) {
            return R.id.filterExpenseButton;
        }
        return R.id.filterAllButton;
    }

    private void openTransactionEditor(Transaction transaction) {
        Intent intent = new Intent(this, AddEditTransactionActivity.class);
        intent.putExtra(AddEditTransactionActivity.EXTRA_TRANSACTION_ID, transaction.getId());
        transactionEditor.launch(intent);
    }

    @Override
    protected void onDestroy() {
        transactions.close();
        super.onDestroy();
    }
}
