package com.example.pocketflow.activity;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.pocketflow.R;
import com.example.pocketflow.adapter.TransactionAdapter;
import com.example.pocketflow.business.FinanceCalculator;
import com.example.pocketflow.database.TransactionDatabaseHelper;
import com.example.pocketflow.model.Category;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.model.TransactionType;
import com.example.pocketflow.model.Wallet;
import com.example.pocketflow.preferences.FinancePreferences;
import com.example.pocketflow.util.BottomNavHelper;
import com.example.pocketflow.util.CurrencyUtils;
import com.example.pocketflow.util.DateUtils;
import com.example.pocketflow.util.EdgeToEdgeUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Màn hình Lịch sử giao dịch có sắp xếp mới nhất trước, lọc loại và lọc theo tháng.
 */
public class TransactionHistoryActivity extends AppCompatActivity {

    public static final String EXTRA_INITIAL_MONTH = "extra_initial_month";

    private static final String STATE_HISTORY_FILTER = "state_history_filter";
    private static final String STATE_SELECTED_MONTH = "state_selected_month";
    private static final String STATE_SEARCH_QUERY = "state_search_query";

    private TransactionDatabaseHelper databaseHelper;
    private FinancePreferences financePreferences;
    private TransactionAdapter adapter;
    private BottomNavigationView bottomNavigation;

    private TextInputEditText etHistorySearch;
    private ChipGroup chipGroupFilter;
    private ImageButton btnHistoryPrevMonth;
    private TextView tvHistoryMonth;
    private ImageButton btnHistoryNextMonth;
    private MaterialButton btnHistoryAllMonths;
    private RecyclerView rvTransactionHistory;
    private TextView tvHistoryEmpty;

    private String currentFilter = TransactionType.FILTER_ALL;
    private String selectedMonthKey = null; // null = tất cả các tháng
    private String searchQuery = "";
    private ArrayList<Transaction> cachedTransactions = new ArrayList<>();
    private Map<Long, String> cachedWalletNames = new HashMap<>();
    private final Map<String, String> categoryLabelMap = new HashMap<>();
    private boolean isApplyingFilter = false;
    private AlertDialog deleteDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_history);

        databaseHelper = new TransactionDatabaseHelper(this);
        financePreferences = new FinancePreferences(this);
        for (Category category : Category.values()) {
            categoryLabelMap.put(category.getCode(), getString(category.getLabelResId()));
        }

        if (savedInstanceState != null) {
            String restored = savedInstanceState.getString(STATE_HISTORY_FILTER);
            currentFilter = TransactionType.isValidFilter(restored)
                    ? restored
                    : financePreferences.getHistoryFilter();
            String restoredMonth = savedInstanceState.getString(STATE_SELECTED_MONTH);
            selectedMonthKey = DateUtils.isValidMonthKey(restoredMonth) ? restoredMonth : null;
            String restoredQuery = savedInstanceState.getString(STATE_SEARCH_QUERY, "");
            searchQuery = restoredQuery != null ? restoredQuery : "";
        } else {
            currentFilter = financePreferences.getHistoryFilter();
            String initialMonth = getIntent().getStringExtra(EXTRA_INITIAL_MONTH);
            selectedMonthKey = DateUtils.isValidMonthKey(initialMonth) ? initialMonth : null;
        }

        bindViews();
        if (!searchQuery.isEmpty()) {
            etHistorySearch.setText(searchQuery);
            etHistorySearch.setSelection(searchQuery.length());
        }
        EdgeToEdgeUtils.applySystemBarInsetsWithBottomNav(
                this,
                findViewById(R.id.topBar),
                bottomNavigation
        );
        BottomNavHelper.setup(this, bottomNavigation, R.id.nav_history, new BottomNavHelper.MonthProvider() {
            @Override
            public String getSelectedMonthKey() {
                return selectedMonthKey != null ? selectedMonthKey : DateUtils.getCurrentMonthKey();
            }
        });

        setupRecyclerView();
        applyFilterChipSelection(currentFilter);
        updateMonthHeader();
        setupListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshHistory();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_HISTORY_FILTER, currentFilter);
        if (selectedMonthKey != null) {
            outState.putString(STATE_SELECTED_MONTH, selectedMonthKey);
        }
        outState.putString(STATE_SEARCH_QUERY, searchQuery);
    }

    @Override
    protected void onDestroy() {
        if (deleteDialog != null && deleteDialog.isShowing()) {
            deleteDialog.dismiss();
        }
        databaseHelper.close();
        super.onDestroy();
    }

    private void bindViews() {
        bottomNavigation = findViewById(R.id.bottomNavigation);
        etHistorySearch = findViewById(R.id.etHistorySearch);
        chipGroupFilter = findViewById(R.id.chipGroupFilter);
        btnHistoryPrevMonth = findViewById(R.id.btnHistoryPrevMonth);
        tvHistoryMonth = findViewById(R.id.tvHistoryMonth);
        btnHistoryNextMonth = findViewById(R.id.btnHistoryNextMonth);
        btnHistoryAllMonths = findViewById(R.id.btnHistoryAllMonths);
        rvTransactionHistory = findViewById(R.id.rvTransactionHistory);
        tvHistoryEmpty = findViewById(R.id.tvHistoryEmpty);
    }

    private void updateMonthHeader() {
        String currentMonthKey = DateUtils.getCurrentMonthKey();
        if (selectedMonthKey == null) {
            tvHistoryMonth.setText(R.string.history_all_months);
            btnHistoryNextMonth.setEnabled(false);
            btnHistoryNextMonth.setAlpha(0.35f);
            btnHistoryAllMonths.setVisibility(View.GONE);
        } else {
            String displayMonth = DateUtils.formatDisplayMonth(selectedMonthKey);
            tvHistoryMonth.setText(getString(R.string.dashboard_month_label, displayMonth));
            boolean canGoNext = !DateUtils.isAfterMonth(
                    DateUtils.shiftMonthKey(selectedMonthKey, 1),
                    currentMonthKey
            );
            btnHistoryNextMonth.setEnabled(canGoNext);
            btnHistoryNextMonth.setAlpha(canGoNext ? 1.0f : 0.35f);
            btnHistoryAllMonths.setVisibility(View.VISIBLE);
        }
    }

    private void setupRecyclerView() {
        adapter = new TransactionAdapter(new TransactionAdapter.OnTransactionActionListener() {
            @Override
            public void onTransactionClick(Transaction transaction) {
                Intent intent = new Intent(TransactionHistoryActivity.this, AddEditTransactionActivity.class);
                intent.putExtra(AddEditTransactionActivity.EXTRA_TRANSACTION_ID, transaction.getId());
                startActivity(intent);
            }

            @Override
            public void onTransactionLongClick(Transaction transaction) {
                showDeleteConfirmation(transaction);
            }
        });
        rvTransactionHistory.setLayoutManager(new LinearLayoutManager(this));
        rvTransactionHistory.setAdapter(adapter);
    }

    private void applyFilterChipSelection(String filter) {
        isApplyingFilter = true;
        if (TransactionType.INCOME.equals(filter)) {
            chipGroupFilter.check(R.id.chipFilterIncome);
        } else if (TransactionType.EXPENSE.equals(filter)) {
            chipGroupFilter.check(R.id.chipFilterExpense);
        } else if (TransactionType.DEBT.equals(filter)) {
            chipGroupFilter.check(R.id.chipFilterDebt);
        } else if (TransactionType.LOAN.equals(filter)) {
            chipGroupFilter.check(R.id.chipFilterLoan);
        } else {
            chipGroupFilter.check(R.id.chipFilterAll);
        }
        isApplyingFilter = false;
    }

    private void setupListeners() {
        etHistorySearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                searchQuery = s != null ? s.toString() : "";
                applyFiltersAndRender();
            }
        });

        etHistorySearch.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                    v.clearFocus();
                    InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (imm != null) {
                        imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
                    }
                    return true;
                }
                return false;
            }
        });

        btnHistoryPrevMonth.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (selectedMonthKey == null) {
                    selectedMonthKey = DateUtils.getCurrentMonthKey();
                } else {
                    selectedMonthKey = DateUtils.shiftMonthKey(selectedMonthKey, -1);
                }
                updateMonthHeader();
                refreshHistory();
            }
        });

        btnHistoryNextMonth.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (selectedMonthKey == null) {
                    return;
                }
                String nextMonth = DateUtils.shiftMonthKey(selectedMonthKey, 1);
                if (!DateUtils.isAfterMonth(nextMonth, DateUtils.getCurrentMonthKey())) {
                    selectedMonthKey = nextMonth;
                    updateMonthHeader();
                    refreshHistory();
                }
            }
        });

        btnHistoryAllMonths.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedMonthKey = null;
                updateMonthHeader();
                refreshHistory();
            }
        });

        FloatingActionButton fabAddHistory = findViewById(R.id.fabAddHistory);
        fabAddHistory.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(TransactionHistoryActivity.this, AddEditTransactionActivity.class);
                startActivity(intent);
            }
        });

        chipGroupFilter.setOnCheckedStateChangeListener(new ChipGroup.OnCheckedStateChangeListener() {
            @Override
            public void onCheckedChanged(@NonNull ChipGroup group, @NonNull List<Integer> checkedIds) {
                if (isApplyingFilter || checkedIds.isEmpty()) {
                    return;
                }
                int checkedId = checkedIds.get(0);
                String selected;
                if (checkedId == R.id.chipFilterIncome) {
                    selected = TransactionType.INCOME;
                } else if (checkedId == R.id.chipFilterExpense) {
                    selected = TransactionType.EXPENSE;
                } else if (checkedId == R.id.chipFilterDebt) {
                    selected = TransactionType.DEBT;
                } else if (checkedId == R.id.chipFilterLoan) {
                    selected = TransactionType.LOAN;
                } else {
                    selected = TransactionType.FILTER_ALL;
                }

                currentFilter = selected;
                boolean saved = financePreferences.setHistoryFilter(currentFilter);
                if (!saved) {
                    Toast.makeText(
                            TransactionHistoryActivity.this,
                            R.string.filter_save_failed,
                            Toast.LENGTH_LONG
                    ).show();
                }
                refreshHistory();
            }
        });
    }

    public void refreshHistory() {
        updateMonthHeader();
        cachedTransactions = databaseHelper.getAllTransactions();
        ArrayList<Wallet> wallets = databaseHelper.getAllWallets();
        if (databaseHelper.didLastReadFail()) {
            Toast.makeText(this, R.string.toast_storage_read_failed, Toast.LENGTH_LONG).show();
        }
        cachedWalletNames = new HashMap<>();
        for (Wallet wallet : wallets) {
            cachedWalletNames.put(wallet.getId(), wallet.getName());
        }
        adapter.setWalletNameMap(cachedWalletNames);

        applyFiltersAndRender();
    }

    private void applyFiltersAndRender() {
        ArrayList<Transaction> monthFiltered = (selectedMonthKey != null)
                ? FinanceCalculator.filterByMonth(cachedTransactions, selectedMonthKey)
                : cachedTransactions;
        ArrayList<Transaction> typeFiltered = FinanceCalculator.filterByType(monthFiltered, currentFilter);

        String trimmedQuery = searchQuery == null ? "" : searchQuery.trim();
        ArrayList<Transaction> result;
        if (!trimmedQuery.isEmpty()) {
            result = FinanceCalculator.searchTransactions(
                    typeFiltered, trimmedQuery, categoryLabelMap, cachedWalletNames);
        } else {
            result = FinanceCalculator.sortNewestFirst(typeFiltered);
        }

        adapter.submitList(result);

        if (result.isEmpty()) {
            rvTransactionHistory.setVisibility(View.GONE);
            tvHistoryEmpty.setVisibility(View.VISIBLE);
            tvHistoryEmpty.setText(!trimmedQuery.isEmpty()
                    ? R.string.dashboard_search_empty
                    : resolveEmptyMessage(currentFilter));
        } else {
            tvHistoryEmpty.setVisibility(View.GONE);
            rvTransactionHistory.setVisibility(View.VISIBLE);
        }
    }

    private int resolveEmptyMessage(String filter) {
        if (TransactionType.INCOME.equals(filter)) {
            return R.string.history_empty_income;
        }
        if (TransactionType.EXPENSE.equals(filter)) {
            return R.string.history_empty_expense;
        }
        if (TransactionType.DEBT.equals(filter)) {
            return R.string.history_empty_debt;
        }
        if (TransactionType.LOAN.equals(filter)) {
            return R.string.history_empty_loan;
        }
        return R.string.history_empty_all;
    }

    private void showDeleteConfirmation(Transaction transaction) {
        String amountText = CurrencyUtils.formatVnd(transaction.getAmount());
        String message = getString(R.string.dialog_delete_message_detail, transaction.getDescription(), amountText);
        deleteDialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_delete_title)
                .setMessage(message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        boolean deleted = databaseHelper.deleteTransaction(transaction.getId());
                        if (deleted) {
                            Toast.makeText(
                                    TransactionHistoryActivity.this,
                                    R.string.toast_transaction_deleted,
                                    Toast.LENGTH_SHORT
                            ).show();
                            refreshHistory();
                        } else {
                            Toast.makeText(
                                    TransactionHistoryActivity.this,
                                    R.string.toast_transaction_delete_failed,
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }
                })
                .show();
    }
}
