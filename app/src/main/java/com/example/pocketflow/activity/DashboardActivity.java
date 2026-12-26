package com.example.pocketflow.activity;

import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.pocketflow.R;
import com.example.pocketflow.adapter.DebtLoanReminderAdapter;
import com.example.pocketflow.adapter.TransactionAdapter;
import com.example.pocketflow.adapter.WalletAdapter;
import com.example.pocketflow.business.FinanceCalculator;
import com.example.pocketflow.business.TransactionValidator;
import com.example.pocketflow.database.SampleDataHelper;
import com.example.pocketflow.database.TransactionDatabaseHelper;
import com.example.pocketflow.model.Category;
import com.example.pocketflow.model.CategorySummary;
import com.example.pocketflow.model.DashboardSummary;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.model.TransactionType;
import com.example.pocketflow.model.Wallet;
import com.example.pocketflow.model.WalletSummary;
import com.example.pocketflow.model.WalletType;
import com.example.pocketflow.preferences.FinancePreferences;
import com.example.pocketflow.util.BottomNavHelper;
import com.example.pocketflow.util.CategoryStyleUtils;
import com.example.pocketflow.util.CurrencyUtils;
import com.example.pocketflow.util.DateUtils;
import com.example.pocketflow.util.EdgeToEdgeUtils;
import com.example.pocketflow.view.ExpenseDonutChartView;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * Màn hình Tổng quan: tổng số dư tất cả ví, quản lý ví, tìm kiếm giao dịch, thu/chi/vay/nợ và ngân sách.
 */
public class DashboardActivity extends AppCompatActivity {

    private static final int RECENT_TRANSACTION_LIMIT = 5;
    private static final String STATE_BUDGET_DIALOG_OPEN = "state_budget_dialog_open";
    private static final String STATE_BUDGET_DRAFT = "state_budget_draft";
    private static final String STATE_SELECTED_MONTH = "state_selected_month";
    private static final String STATE_SEARCH_QUERY = "state_search_query";

    private TransactionDatabaseHelper databaseHelper;
    private FinancePreferences financePreferences;
    private TransactionAdapter recentAdapter;
    private TransactionAdapter searchAdapter;
    private WalletAdapter walletAdapter;
    private DebtLoanReminderAdapter reminderAdapter;
    private BottomNavigationView bottomNavigation;

    private TextView tvTotalWalletsBalance;
    private RecyclerView rvWallets;
    private TextInputEditText etDashboardSearch;
    private LinearLayout layoutSearchResults;
    private TextView tvSearchResultsHeader;
    private View cardSearchEmpty;
    private RecyclerView rvSearchResults;
    private LinearLayout layoutDashboardContent;

    private TextView tvAppTitle;
    private FrameLayout btnOpenStatistics;
    private TextView tvDonutPeriod;
    private TextView tvDonutEmpty;
    private LinearLayout layoutDonutContent;
    private ExpenseDonutChartView expenseDonutChart;
    private LinearLayout layoutDonutLegend;

    private TextView tvCurrentMonth;
    private ImageButton btnPrevMonth;
    private ImageButton btnNextMonth;
    private MaterialButton btnBackToCurrentMonth;
    private TextView tvBalanceLabel;
    private TextView tvBalance;
    private TextView tvTotalIncome;
    private TextView tvTotalExpense;
    private TextView tvTotalDebt;
    private TextView tvTotalLoan;
    private MaterialButton btnEditBudget;
    private LinearLayout layoutBudgetUnset;
    private LinearLayout layoutBudgetDetails;
    private TextView tvBudgetAmount;
    private TextView tvBudgetSpent;
    private TextView tvBudgetRemaining;
    private ProgressBar progressBudget;
    private TextView tvBudgetUsageNote;
    private TextView tvOverBudgetWarning;
    private View cardRecentEmpty;
    private RecyclerView rvRecentTransactions;
    private View cardDebtLoanReminders;
    private TextView tvRemindersCount;
    private RecyclerView rvDebtLoanReminders;

    private AlertDialog activeBudgetDialog;
    private TextInputEditText activeBudgetInput;
    private AlertDialog activeActionDialog;
    private boolean isBudgetDialogOpen = false;
    private String currentMonthKey;
    private String selectedMonthKey;
    private String searchQuery = "";

    private ArrayList<Transaction> cachedTransactions = new ArrayList<>();
    private ArrayList<Wallet> cachedWallets = new ArrayList<>();
    private Map<Long, String> walletNameMap = new HashMap<>();
    private Map<String, String> categoryLabelMap = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        databaseHelper = new TransactionDatabaseHelper(this);
        financePreferences = new FinancePreferences(this);
        currentMonthKey = DateUtils.getCurrentMonthKey();

        for (Category category : Category.values()) {
            categoryLabelMap.put(category.getCode(), getString(category.getLabelResId()));
        }

        if (savedInstanceState != null) {
            String restoredMonth = savedInstanceState.getString(STATE_SELECTED_MONTH, currentMonthKey);
            selectedMonthKey = DateUtils.isValidMonthKey(restoredMonth) ? restoredMonth : currentMonthKey;
            searchQuery = savedInstanceState.getString(STATE_SEARCH_QUERY, "");
        } else {
            String intentMonth = getIntent().getStringExtra(BottomNavHelper.EXTRA_SELECTED_MONTH);
            selectedMonthKey = (DateUtils.isValidMonthKey(intentMonth)
                    && !DateUtils.isAfterMonth(intentMonth, currentMonthKey))
                    ? intentMonth
                    : currentMonthKey;
        }

        bindViews();
        applyBrandTitle();
        EdgeToEdgeUtils.applySystemBarInsetsWithBottomNav(
                this,
                findViewById(R.id.headerContainer),
                bottomNavigation
        );
        setupBottomNav();
        setupRecyclerViews();
        setupListeners();

        if (!searchQuery.isEmpty()) {
            etDashboardSearch.setText(searchQuery);
            etDashboardSearch.setSelection(searchQuery.length());
        }

        if (savedInstanceState != null && savedInstanceState.getBoolean(STATE_BUDGET_DIALOG_OPEN, false)) {
            String draft = savedInstanceState.getString(STATE_BUDGET_DRAFT, "");
            showBudgetDialog(draft);
        }
    }

    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String intentMonth = intent.getStringExtra(BottomNavHelper.EXTRA_SELECTED_MONTH);
        if (DateUtils.isValidMonthKey(intentMonth)
                && !DateUtils.isAfterMonth(intentMonth, DateUtils.getCurrentMonthKey())) {
            selectedMonthKey = intentMonth;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        currentMonthKey = DateUtils.getCurrentMonthKey();
        if (!DateUtils.isValidMonthKey(selectedMonthKey)
                || DateUtils.isAfterMonth(selectedMonthKey, currentMonthKey)) {
            selectedMonthKey = currentMonthKey;
        }
        setupBottomNav();
        refreshDashboard();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SELECTED_MONTH, selectedMonthKey);
        outState.putString(STATE_SEARCH_QUERY, searchQuery);
        outState.putBoolean(STATE_BUDGET_DIALOG_OPEN, isBudgetDialogOpen);
        if (isBudgetDialogOpen && activeBudgetInput != null && activeBudgetInput.getText() != null) {
            outState.putString(STATE_BUDGET_DRAFT, activeBudgetInput.getText().toString());
        }
    }

    @Override
    protected void onDestroy() {
        if (activeBudgetDialog != null && activeBudgetDialog.isShowing()) {
            activeBudgetDialog.dismiss();
        }
        if (activeActionDialog != null && activeActionDialog.isShowing()) {
            activeActionDialog.dismiss();
        }
        databaseHelper.close();
        super.onDestroy();
    }

    private void applyBrandTitle() {
        String brand = getString(R.string.app_name);
        int flowIndex = brand.indexOf("Flow");
        if (flowIndex >= 0) {
            SpannableString spannable = new SpannableString(brand);
            spannable.setSpan(
                    new ForegroundColorSpan(ContextCompat.getColor(this, R.color.primary_green)),
                    flowIndex,
                    brand.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            );
            tvAppTitle.setText(spannable);
        }
    }

    private void bindViews() {
        bottomNavigation = findViewById(R.id.bottomNavigation);
        tvAppTitle = findViewById(R.id.tvAppTitle);
        btnOpenStatistics = findViewById(R.id.btnOpenStatistics);
        tvTotalWalletsBalance = findViewById(R.id.tvTotalWalletsBalance);
        rvWallets = findViewById(R.id.rvWallets);
        etDashboardSearch = findViewById(R.id.etDashboardSearch);
        layoutSearchResults = findViewById(R.id.layoutSearchResults);
        tvSearchResultsHeader = findViewById(R.id.tvSearchResultsHeader);
        cardSearchEmpty = findViewById(R.id.cardSearchEmpty);
        rvSearchResults = findViewById(R.id.rvSearchResults);
        layoutDashboardContent = findViewById(R.id.layoutDashboardContent);

        tvDonutPeriod = findViewById(R.id.tvDonutPeriod);
        tvDonutEmpty = findViewById(R.id.tvDonutEmpty);
        layoutDonutContent = findViewById(R.id.layoutDonutContent);
        expenseDonutChart = findViewById(R.id.expenseDonutChart);
        layoutDonutLegend = findViewById(R.id.layoutDonutLegend);

        tvCurrentMonth = findViewById(R.id.tvCurrentMonth);
        btnPrevMonth = findViewById(R.id.btnPrevMonth);
        btnNextMonth = findViewById(R.id.btnNextMonth);
        btnBackToCurrentMonth = findViewById(R.id.btnBackToCurrentMonth);
        tvBalanceLabel = findViewById(R.id.tvBalanceLabel);
        tvBalance = findViewById(R.id.tvBalance);
        tvTotalIncome = findViewById(R.id.tvTotalIncome);
        tvTotalExpense = findViewById(R.id.tvTotalExpense);
        tvTotalDebt = findViewById(R.id.tvTotalDebt);
        tvTotalLoan = findViewById(R.id.tvTotalLoan);
        btnEditBudget = findViewById(R.id.btnEditBudget);
        layoutBudgetUnset = findViewById(R.id.layoutBudgetUnset);
        layoutBudgetDetails = findViewById(R.id.layoutBudgetDetails);
        tvBudgetAmount = findViewById(R.id.tvBudgetAmount);
        tvBudgetSpent = findViewById(R.id.tvBudgetSpent);
        tvBudgetRemaining = findViewById(R.id.tvBudgetRemaining);
        progressBudget = findViewById(R.id.progressBudget);
        tvBudgetUsageNote = findViewById(R.id.tvBudgetUsageNote);
        tvOverBudgetWarning = findViewById(R.id.tvOverBudgetWarning);
        cardRecentEmpty = findViewById(R.id.cardRecentEmpty);
        rvRecentTransactions = findViewById(R.id.rvRecentTransactions);
        cardDebtLoanReminders = findViewById(R.id.cardDebtLoanReminders);
        tvRemindersCount = findViewById(R.id.tvRemindersCount);
        rvDebtLoanReminders = findViewById(R.id.rvDebtLoanReminders);
    }

    private void setupBottomNav() {
        BottomNavHelper.setup(this, bottomNavigation, R.id.nav_dashboard, new BottomNavHelper.MonthProvider() {
            @Override
            public String getSelectedMonthKey() {
                return selectedMonthKey;
            }
        });
    }

    private void setupRecyclerViews() {
        walletAdapter = new WalletAdapter(new WalletAdapter.OnWalletClickListener() {
            @Override
            public void onWalletClick(WalletSummary walletSummary) {
                showWalletDialog(walletSummary);
            }
        });
        rvWallets.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvWallets.setAdapter(walletAdapter);

        reminderAdapter = new DebtLoanReminderAdapter(new DebtLoanReminderAdapter.OnReminderActionListener() {
            @Override
            public void onReminderClick(Transaction transaction) {
                openEditTransaction(transaction.getId());
            }

            @Override
            public void onSettleClick(Transaction transaction) {
                showSettleConfirmationDialog(transaction);
            }
        });
        rvDebtLoanReminders.setLayoutManager(new LinearLayoutManager(this));
        rvDebtLoanReminders.setAdapter(reminderAdapter);

        TransactionAdapter.OnTransactionActionListener txListener =
                new TransactionAdapter.OnTransactionActionListener() {
                    @Override
                    public void onTransactionClick(Transaction transaction) {
                        openEditTransaction(transaction.getId());
                    }

                    @Override
                    public void onTransactionLongClick(Transaction transaction) {
                        showDeleteConfirmation(transaction);
                    }
                };

        recentAdapter = new TransactionAdapter(txListener);
        rvRecentTransactions.setLayoutManager(new LinearLayoutManager(this));
        rvRecentTransactions.setAdapter(recentAdapter);

        searchAdapter = new TransactionAdapter(txListener);
        rvSearchResults.setLayoutManager(new LinearLayoutManager(this));
        rvSearchResults.setAdapter(searchAdapter);
    }

    private void setupListeners() {
        ImageButton btnLoadSampleData = findViewById(R.id.btnLoadSampleData);
        MaterialButton btnCreateWallet = findViewById(R.id.btnCreateWallet);
        MaterialButton btnViewAllHistory = findViewById(R.id.btnViewAllHistory);
        MaterialButton btnOpenCategoryBudgets = findViewById(R.id.btnOpenCategoryBudgets);
        ExtendedFloatingActionButton fabAddTransaction = findViewById(R.id.fabAddTransaction);

        btnCreateWallet.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showWalletDialog(null);
            }
        });

        btnOpenStatistics.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(DashboardActivity.this, StatisticsActivity.class);
                intent.putExtra(BottomNavHelper.EXTRA_SELECTED_MONTH, selectedMonthKey);
                startActivity(intent);
                overridePendingTransition(0, 0);
            }
        });

        etDashboardSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString() : "";
                applySearchState();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        btnViewAllHistory.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(DashboardActivity.this, TransactionHistoryActivity.class);
                if (!selectedMonthKey.equals(currentMonthKey)) {
                    intent.putExtra(TransactionHistoryActivity.EXTRA_INITIAL_MONTH, selectedMonthKey);
                }
                startActivity(intent);
                overridePendingTransition(0, 0);
            }
        });

        btnOpenCategoryBudgets.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(DashboardActivity.this, BudgetActivity.class);
                intent.putExtra(BottomNavHelper.EXTRA_SELECTED_MONTH, selectedMonthKey);
                startActivity(intent);
                overridePendingTransition(0, 0);
            }
        });

        btnPrevMonth.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedMonthKey = DateUtils.shiftMonthKey(selectedMonthKey, -1);
                refreshDashboard();
            }
        });

        btnNextMonth.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String nextMonth = DateUtils.shiftMonthKey(selectedMonthKey, 1);
                if (!DateUtils.isAfterMonth(nextMonth, currentMonthKey)) {
                    selectedMonthKey = nextMonth;
                    refreshDashboard();
                }
            }
        });

        btnBackToCurrentMonth.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedMonthKey = currentMonthKey;
                refreshDashboard();
            }
        });

        fabAddTransaction.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(DashboardActivity.this, AddEditTransactionActivity.class);
                startActivity(intent);
            }
        });

        btnEditBudget.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!selectedMonthKey.equals(currentMonthKey)) {
                    return;
                }
                Long existingBudget = financePreferences.getMonthlyBudget(selectedMonthKey);
                String initialValue = existingBudget != null ? String.valueOf(existingBudget) : "";
                showBudgetDialog(initialValue);
            }
        });

        btnLoadSampleData.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSampleDataConfirmation();
            }
        });
    }

    private void openEditTransaction(long transactionId) {
        Intent intent = new Intent(this, AddEditTransactionActivity.class);
        intent.putExtra(AddEditTransactionActivity.EXTRA_TRANSACTION_ID, transactionId);
        startActivity(intent);
    }

    public void refreshDashboard() {
        String displayMonth = DateUtils.formatDisplayMonth(selectedMonthKey);
        boolean isViewingCurrentMonth = selectedMonthKey.equals(currentMonthKey);
        tvCurrentMonth.setText(getString(R.string.dashboard_month_label, displayMonth));
        btnNextMonth.setEnabled(!isViewingCurrentMonth);
        btnNextMonth.setAlpha(isViewingCurrentMonth ? 0.35f : 1.0f);
        btnBackToCurrentMonth.setVisibility(isViewingCurrentMonth ? View.GONE : View.VISIBLE);
        tvBalanceLabel.setText(isViewingCurrentMonth
                ? getString(R.string.dashboard_balance_label)
                : getString(R.string.dashboard_balance_month_label, displayMonth));

        cachedTransactions = databaseHelper.getAllTransactions();
        cachedWallets = databaseHelper.getAllWallets();
        if (databaseHelper.didLastReadFail()) {
            Toast.makeText(this, R.string.toast_storage_read_failed, Toast.LENGTH_LONG).show();
        }

        walletNameMap.clear();
        for (Wallet wallet : cachedWallets) {
            walletNameMap.put(wallet.getId(), wallet.getName());
        }
        recentAdapter.setWalletNameMap(walletNameMap);
        searchAdapter.setWalletNameMap(walletNameMap);
        reminderAdapter.setWalletNameMap(walletNameMap);

        ArrayList<WalletSummary> walletSummaries =
                FinanceCalculator.calculateWalletSummaries(cachedWallets, cachedTransactions);
        long totalWalletsBalance = FinanceCalculator.calculateTotalWalletsBalance(walletSummaries);
        tvTotalWalletsBalance.setText(CurrencyUtils.formatVnd(totalWalletsBalance));
        tvTotalWalletsBalance.setTextColor(totalWalletsBalance < 0L
                ? ContextCompat.getColor(this, R.color.expense_red)
                : ContextCompat.getColor(this, R.color.text_primary));
        walletAdapter.submitList(walletSummaries);

        DashboardSummary summary = FinanceCalculator.calculateDashboardSummary(
                cachedTransactions,
                selectedMonthKey,
                RECENT_TRANSACTION_LIMIT
        );

        tvBalance.setText(CurrencyUtils.formatVnd(summary.getBalance()));
        int balanceColor = summary.getBalance() < 0L
                ? ContextCompat.getColor(this, R.color.expense_red)
                : ContextCompat.getColor(this, R.color.text_primary);
        tvBalance.setTextColor(balanceColor);

        tvTotalIncome.setText(CurrencyUtils.formatVnd(summary.getTotalIncome()));
        tvTotalExpense.setText(CurrencyUtils.formatVnd(summary.getTotalExpense()));
        tvTotalDebt.setText(CurrencyUtils.formatVnd(summary.getTotalDebt()));
        tvTotalLoan.setText(CurrencyUtils.formatVnd(summary.getTotalLoan()));

        renderBudget(summary.getTotalExpense());
        renderDebtLoanReminders(cachedTransactions);
        renderExpenseOverview(summary, isViewingCurrentMonth, displayMonth);
        renderRecentTransactions(summary);
        applySearchState();
    }

    private void renderDebtLoanReminders(ArrayList<Transaction> allTransactions) {
        ArrayList<Transaction> openReminders = FinanceCalculator.getOpenDebtLoanReminders(allTransactions);
        if (openReminders.isEmpty()) {
            cardDebtLoanReminders.setVisibility(View.GONE);
            return;
        }
        cardDebtLoanReminders.setVisibility(View.VISIBLE);
        tvRemindersCount.setText(getString(R.string.dashboard_reminders_count, openReminders.size()));
        reminderAdapter.submitList(openReminders, DateUtils.getTodayIsoDate());
    }

    private void showSettleConfirmationDialog(Transaction original) {
        boolean isDebt = TransactionType.DEBT.equals(original.getType());
        String walletName = walletNameMap.get(original.getWalletId());
        if (walletName == null) {
            walletName = "";
        }
        String amountText = CurrencyUtils.formatVnd(original.getAmount());
        int titleRes = isDebt ? R.string.dialog_settle_debt_title : R.string.dialog_settle_loan_title;
        String message = getString(
                isDebt ? R.string.dialog_settle_debt_message : R.string.dialog_settle_loan_message,
                original.getDescription(),
                amountText,
                walletName
        );
        activeActionDialog = new MaterialAlertDialogBuilder(this)
                .setTitle(titleRes)
                .setMessage(message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(isDebt ? R.string.action_settle_debt : R.string.action_settle_loan,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                String settlementDesc = getString(
                                        isDebt ? R.string.settlement_desc_repay : R.string.settlement_desc_collect,
                                        original.getDescription()
                                );
                                Transaction settlementTx = FinanceCalculator.buildSettlementTransaction(
                                        original,
                                        DateUtils.getTodayIsoDate(),
                                        settlementDesc
                                );
                                boolean ok = settlementTx != null
                                        && databaseHelper.settleDebtOrLoanTransaction(original.getId(), settlementTx);
                                if (ok) {
                                    Toast.makeText(
                                            DashboardActivity.this,
                                            R.string.toast_settlement_success,
                                            Toast.LENGTH_SHORT
                                    ).show();
                                    refreshDashboard();
                                } else {
                                    Toast.makeText(
                                            DashboardActivity.this,
                                            R.string.toast_settlement_failed,
                                            Toast.LENGTH_LONG
                                    ).show();
                                }
                            }
                        })
                .show();
    }

    private void renderExpenseOverview(DashboardSummary summary, boolean isCurrentMonth, String displayMonth) {
        tvDonutPeriod.setText(isCurrentMonth
                ? getString(R.string.action_current_month)
                : getString(R.string.dashboard_month_label, displayMonth));

        ArrayList<CategorySummary> categories = summary.getCategorySummaries();
        if (categories == null || categories.isEmpty() || summary.getTotalExpense() <= 0L) {
            tvDonutEmpty.setVisibility(View.VISIBLE);
            layoutDonutContent.setVisibility(View.GONE);
            return;
        }

        tvDonutEmpty.setVisibility(View.GONE);
        layoutDonutContent.setVisibility(View.VISIBLE);
        expenseDonutChart.setData(categories, summary.getTotalExpense());

        layoutDonutLegend.removeAllViews();
        int maxRows = Math.min(5, categories.size());
        int dotSize = dpToPx(9);
        int rowSpacing = dpToPx(8);
        int gap = dpToPx(8);
        int textPrimary = ContextCompat.getColor(this, R.color.text_primary);
        int textMuted = ContextCompat.getColor(this, R.color.text_muted);

        for (int i = 0; i < maxRows; i++) {
            CategorySummary item = categories.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            if (i > 0) {
                rowParams.topMargin = rowSpacing;
            }
            row.setLayoutParams(rowParams);

            View dot = new View(this);
            dot.setBackgroundResource(R.drawable.bg_icon_circle);
            int accentColor = ContextCompat.getColor(
                    this,
                    CategoryStyleUtils.getAccentColorRes(item.getCategoryCode(), TransactionType.EXPENSE)
            );
            ViewCompat.setBackgroundTintList(dot, ColorStateList.valueOf(accentColor));
            LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(dotSize, dotSize);
            dotParams.setMarginEnd(gap);
            row.addView(dot, dotParams);

            Category category = Category.fromCode(item.getCategoryCode());
            String label = category != null ? getString(category.getLabelResId()) : item.getCategoryCode();
            TextView tvName = new TextView(this);
            tvName.setText(label);
            tvName.setTextColor(textMuted);
            tvName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            tvName.setSingleLine(true);
            tvName.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
            );
            nameParams.setMarginEnd(gap);
            row.addView(tvName, nameParams);

            TextView tvAmount = new TextView(this);
            tvAmount.setText(CurrencyUtils.formatVnd(item.getTotalAmount()));
            tvAmount.setTextColor(textPrimary);
            tvAmount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            tvAmount.setSingleLine(true);
            row.addView(tvAmount);

            layoutDonutLegend.addView(row);
        }
    }

    private int dpToPx(int dp) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics()
        ));
    }

    private void applySearchState() {
        String trimmed = searchQuery != null ? searchQuery.trim() : "";
        if (trimmed.isEmpty()) {
            layoutSearchResults.setVisibility(View.GONE);
            layoutDashboardContent.setVisibility(View.VISIBLE);
            return;
        }

        layoutDashboardContent.setVisibility(View.GONE);
        layoutSearchResults.setVisibility(View.VISIBLE);

        ArrayList<Transaction> matches = FinanceCalculator.searchTransactions(
                cachedTransactions,
                trimmed,
                categoryLabelMap,
                walletNameMap
        );
        tvSearchResultsHeader.setText(getString(R.string.dashboard_search_results_title, matches.size()));
        searchAdapter.submitList(matches);

        if (matches.isEmpty()) {
            cardSearchEmpty.setVisibility(View.VISIBLE);
            rvSearchResults.setVisibility(View.GONE);
        } else {
            cardSearchEmpty.setVisibility(View.GONE);
            rvSearchResults.setVisibility(View.VISIBLE);
        }
    }

    private void renderBudget(long monthExpense) {
        boolean isCurrentMonth = selectedMonthKey.equals(currentMonthKey);
        btnEditBudget.setEnabled(isCurrentMonth);
        btnEditBudget.setAlpha(isCurrentMonth ? 1.0f : 0.4f);

        Long configuredBudget = financePreferences.getMonthlyBudget(selectedMonthKey);
        if (configuredBudget == null) {
            btnEditBudget.setText(R.string.dashboard_budget_set);
            layoutBudgetUnset.setVisibility(View.VISIBLE);
            layoutBudgetDetails.setVisibility(View.GONE);
            return;
        }

        btnEditBudget.setText(R.string.dashboard_budget_update);
        layoutBudgetUnset.setVisibility(View.GONE);
        layoutBudgetDetails.setVisibility(View.VISIBLE);

        long remaining = FinanceCalculator.calculateRemainingBudget(configuredBudget, monthExpense);
        tvBudgetAmount.setText(CurrencyUtils.formatVnd(configuredBudget));
        tvBudgetSpent.setText(CurrencyUtils.formatVnd(monthExpense));
        tvBudgetRemaining.setText(CurrencyUtils.formatVnd(remaining));

        boolean isOverBudget = remaining < 0L;
        if (isOverBudget) {
            tvBudgetRemaining.setTextColor(ContextCompat.getColor(this, R.color.expense_red));
            tvOverBudgetWarning.setVisibility(View.VISIBLE);
        } else {
            tvBudgetRemaining.setTextColor(ContextCompat.getColor(this, R.color.emerald));
            tvOverBudgetWarning.setVisibility(View.GONE);
        }

        if (configuredBudget == 0L) {
            progressBudget.setProgress(monthExpense > 0L ? 100 : 0);
            int barColor = monthExpense > 0L
                    ? ContextCompat.getColor(this, R.color.expense_red)
                    : ContextCompat.getColor(this, R.color.emerald);
            progressBudget.setProgressTintList(ColorStateList.valueOf(barColor));
            tvBudgetUsageNote.setText(R.string.dashboard_budget_zero_note);
        } else {
            int rawPercent = FinanceCalculator.calculateUsagePercent(configuredBudget, monthExpense);
            int clampedProgress = Math.min(100, Math.max(0, rawPercent));
            progressBudget.setProgress(clampedProgress);
            int barColor;
            if (isOverBudget) {
                barColor = ContextCompat.getColor(this, R.color.expense_red);
            } else if (rawPercent >= 80) {
                barColor = ContextCompat.getColor(this, R.color.warning_amber);
            } else {
                barColor = ContextCompat.getColor(this, R.color.emerald);
            }
            progressBudget.setProgressTintList(ColorStateList.valueOf(barColor));
            tvBudgetUsageNote.setText(getString(R.string.dashboard_budget_usage_percent, rawPercent));
        }
    }

    private void renderRecentTransactions(DashboardSummary summary) {
        if (summary.getRecentTransactions().isEmpty()) {
            cardRecentEmpty.setVisibility(View.VISIBLE);
            rvRecentTransactions.setVisibility(View.GONE);
        } else {
            cardRecentEmpty.setVisibility(View.GONE);
            rvRecentTransactions.setVisibility(View.VISIBLE);
            recentAdapter.submitList(summary.getRecentTransactions());
        }
    }

    private void showWalletDialog(WalletSummary existingSummary) {
        Wallet existingWallet = existingSummary != null ? existingSummary.getWallet() : null;
        boolean isEdit = existingWallet != null;
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_wallet, null);
        Spinner spinnerWalletType = dialogView.findViewById(R.id.spinnerWalletType);
        TextInputLayout tilWalletName = dialogView.findViewById(R.id.tilWalletName);
        TextInputEditText etWalletName = dialogView.findViewById(R.id.etWalletName);
        TextInputLayout tilWalletBalance = dialogView.findViewById(R.id.tilWalletBalance);
        TextInputEditText etWalletBalance = dialogView.findViewById(R.id.etWalletBalance);
        LinearLayout layoutReconcileSection = dialogView.findViewById(R.id.layoutReconcileSection);
        TextView tvWalletCurrentBalance = dialogView.findViewById(R.id.tvWalletCurrentBalance);
        MaterialButton btnAdjustWalletBalance = dialogView.findViewById(R.id.btnAdjustWalletBalance);

        WalletType[] walletTypes = WalletType.values();
        ArrayList<String> typeLabels = new ArrayList<>();
        int selectedTypeIndex = 0;
        for (int i = 0; i < walletTypes.length; i++) {
            typeLabels.add(getString(walletTypes[i].getLabelResId()));
            if (isEdit && walletTypes[i].getCode().equals(existingWallet.getWalletType())) {
                selectedTypeIndex = i;
            }
        }
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(
                this,
                R.layout.item_spinner_dark,
                typeLabels
        );
        typeAdapter.setDropDownViewResource(R.layout.item_spinner_dropdown_dark);
        spinnerWalletType.setAdapter(typeAdapter);
        spinnerWalletType.setSelection(selectedTypeIndex);

        if (isEdit) {
            etWalletName.setText(existingWallet.getName());
            etWalletBalance.setText(String.valueOf(existingWallet.getInitialBalance()));
            layoutReconcileSection.setVisibility(View.VISIBLE);
            tvWalletCurrentBalance.setText(getString(
                    R.string.wallet_current_balance_format,
                    CurrencyUtils.formatVnd(existingSummary.getCurrentBalance())
            ));
        } else {
            layoutReconcileSection.setVisibility(View.GONE);
            spinnerWalletType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                private boolean firstCall = true;
                private String lastAutoName = "";

                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    String currentText = etWalletName.getText() != null
                            ? etWalletName.getText().toString().trim()
                            : "";
                    String suggestion = TransactionValidator.suggestUniqueWalletName(
                            typeLabels.get(position),
                            cachedWallets
                    );
                    if (firstCall || currentText.isEmpty() || currentText.equals(lastAutoName)) {
                        etWalletName.setText(suggestion);
                        etWalletName.setSelection(suggestion.length());
                        lastAutoName = suggestion;
                        firstCall = false;
                    }
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {
                }
            });
        }

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(isEdit ? R.string.dialog_edit_wallet_title : R.string.dialog_create_wallet_title)
                .setView(dialogView)
                .setPositiveButton(R.string.action_save, null)
                .setNegativeButton(R.string.action_cancel, null);

        if (isEdit) {
            builder.setNeutralButton(R.string.action_delete, null);
        }

        AlertDialog dialog = builder.create();
        if (isEdit) {
            btnAdjustWalletBalance.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                    showAdjustWalletBalanceDialog(existingSummary);
                }
            });
        }
        dialog.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface d) {
                Button saveBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
                saveBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        tilWalletName.setError(null);
                        tilWalletBalance.setError(null);

                        String rawName = etWalletName.getText() != null
                                ? etWalletName.getText().toString()
                                : "";
                        String rawBalance = etWalletBalance.getText() != null
                                ? etWalletBalance.getText().toString()
                                : "";
                        String typeCode = walletTypes[spinnerWalletType.getSelectedItemPosition()].getCode();

                        TransactionValidator.ValidationResult result =
                                TransactionValidator.validateWallet(
                                        rawName,
                                        typeCode,
                                        rawBalance,
                                        cachedWallets,
                                        isEdit ? existingWallet.getId() : -1L
                                );
                        if (!result.isValid()) {
                            if (result.getField() == TransactionValidator.ErrorField.WALLET_NAME) {
                                int errRes;
                                if (result.getErrorCode() == TransactionValidator.ErrorCode.WALLET_NAME_TOO_LONG) {
                                    errRes = R.string.error_wallet_name_too_long;
                                } else if (result.getErrorCode() == TransactionValidator.ErrorCode.DUPLICATE_WALLET_NAME) {
                                    errRes = R.string.error_duplicate_wallet_name;
                                } else {
                                    errRes = R.string.error_empty_wallet_name;
                                }
                                tilWalletName.setError(getString(errRes));
                            } else {
                                int errRes = (result.getErrorCode() == TransactionValidator.ErrorCode.WALLET_BALANCE_TOO_LARGE)
                                        ? R.string.error_wallet_balance_too_large
                                        : R.string.error_invalid_wallet_balance;
                                tilWalletBalance.setError(getString(errRes));
                            }
                            return;
                        }

                        String cleanName = rawName.trim().replaceAll("\\s+", " ");
                        boolean success;
                        if (isEdit) {
                            existingWallet.setName(cleanName);
                            existingWallet.setWalletType(typeCode);
                            existingWallet.setInitialBalance(result.getParsedAmount());
                            success = databaseHelper.updateWallet(existingWallet);
                        } else {
                            Wallet wallet = new Wallet(cleanName, typeCode, result.getParsedAmount());
                            success = databaseHelper.insertWallet(wallet) > 0L;
                        }

                        if (success) {
                            dialog.dismiss();
                            Toast.makeText(DashboardActivity.this, R.string.wallet_saved, Toast.LENGTH_SHORT).show();
                            refreshDashboard();
                        } else {
                            Toast.makeText(DashboardActivity.this, R.string.wallet_save_failed, Toast.LENGTH_LONG).show();
                        }
                    }
                });

                if (isEdit) {
                    Button deleteBtn = dialog.getButton(AlertDialog.BUTTON_NEUTRAL);
                    deleteBtn.setTextColor(ContextCompat.getColor(DashboardActivity.this, R.color.expense_red));
                    deleteBtn.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            dialog.dismiss();
                            showDeleteWalletConfirmation(existingWallet);
                        }
                    });
                }
            }
        });

        activeActionDialog = dialog;
        dialog.show();
    }

    private void showAdjustWalletBalanceDialog(WalletSummary summary) {
        Wallet wallet = summary.getWallet();
        long currentBalance = summary.getCurrentBalance();
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_adjust_balance, null);
        TextView tvAdjustCurrentBalance = dialogView.findViewById(R.id.tvAdjustCurrentBalance);
        TextInputLayout tilActualBalance = dialogView.findViewById(R.id.tilActualBalance);
        TextInputEditText etActualBalance = dialogView.findViewById(R.id.etActualBalance);
        TextView tvAdjustmentPreview = dialogView.findViewById(R.id.tvAdjustmentPreview);

        tvAdjustCurrentBalance.setText(getString(
                R.string.wallet_current_balance_format,
                CurrencyUtils.formatVnd(currentBalance)
        ));
        String initialText = String.valueOf(currentBalance);
        etActualBalance.setText(initialText);
        etActualBalance.setSelection(initialText.length());
        updateAdjustmentPreview(tvAdjustmentPreview, currentBalance, initialText);

        etActualBalance.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tilActualBalance.setError(null);
                updateAdjustmentPreview(tvAdjustmentPreview, currentBalance, s != null ? s.toString() : "");
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.dialog_adjust_balance_title, wallet.getName()))
                .setView(dialogView)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_confirm, null)
                .create();

        dialog.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface d) {
                Button confirmBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
                confirmBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String rawActual = etActualBalance.getText() != null
                                ? etActualBalance.getText().toString()
                                : "";
                        TransactionValidator.ValidationResult result =
                                TransactionValidator.validateActualWalletBalance(rawActual);
                        if (!result.isValid()) {
                            int errRes = (result.getErrorCode() == TransactionValidator.ErrorCode.WALLET_BALANCE_TOO_LARGE)
                                    ? R.string.error_wallet_balance_too_large
                                    : R.string.error_invalid_actual_balance;
                            tilActualBalance.setError(getString(errRes));
                            return;
                        }
                        long actualBalance = result.getParsedAmount();
                        long delta = actualBalance - currentBalance;
                        if (delta == 0L) {
                            dialog.dismiss();
                            Toast.makeText(
                                    DashboardActivity.this,
                                    R.string.toast_balance_already_matched,
                                    Toast.LENGTH_SHORT
                            ).show();
                            return;
                        }
                        if (Math.abs(delta) > TransactionValidator.MAX_AMOUNT) {
                            tilActualBalance.setError(getString(R.string.error_amount_too_large));
                            return;
                        }
                        Transaction adjustmentTx = FinanceCalculator.buildBalanceAdjustmentTransaction(
                                wallet.getId(),
                                currentBalance,
                                actualBalance,
                                DateUtils.getTodayIsoDate(),
                                getString(R.string.adjust_tx_description)
                        );
                        if (adjustmentTx != null && databaseHelper.insertTransaction(adjustmentTx) > 0L) {
                            dialog.dismiss();
                            Toast.makeText(
                                    DashboardActivity.this,
                                    R.string.toast_balance_adjusted,
                                    Toast.LENGTH_SHORT
                            ).show();
                            refreshDashboard();
                        } else {
                            Toast.makeText(
                                    DashboardActivity.this,
                                    R.string.toast_balance_adjust_failed,
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }
                });
            }
        });

        activeActionDialog = dialog;
        dialog.show();
    }

    private void updateAdjustmentPreview(TextView preview, long currentBalance, String rawActual) {
        TransactionValidator.ValidationResult result = TransactionValidator.validateActualWalletBalance(rawActual);
        if (!result.isValid()) {
            preview.setText("");
            return;
        }
        long delta = result.getParsedAmount() - currentBalance;
        if (delta == 0L) {
            preview.setText(R.string.adjust_preview_matched);
            preview.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
        } else if (delta > 0L) {
            preview.setText(getString(R.string.adjust_preview_income, CurrencyUtils.formatVnd(delta)));
            preview.setTextColor(ContextCompat.getColor(this, R.color.primary_green));
        } else {
            preview.setText(getString(R.string.adjust_preview_expense, CurrencyUtils.formatVnd(Math.abs(delta))));
            preview.setTextColor(ContextCompat.getColor(this, R.color.error_light));
        }
    }

    private void showDeleteWalletConfirmation(Wallet targetWallet) {
        if (cachedWallets.size() <= 1) {
            Toast.makeText(this, R.string.wallet_delete_last_error, Toast.LENGTH_LONG).show();
            return;
        }
        Wallet fallbackWallet = null;
        for (Wallet wallet : cachedWallets) {
            if (wallet.getId() != targetWallet.getId()) {
                fallbackWallet = wallet;
                break;
            }
        }
        if (fallbackWallet == null) {
            return;
        }
        final Wallet finalFallback = fallbackWallet;
        int txCount = databaseHelper.getTransactionCountForWallet(targetWallet.getId());
        String message = getString(
                R.string.dialog_delete_wallet_message,
                targetWallet.getName(),
                txCount,
                finalFallback.getName()
        );
        activeActionDialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_delete_wallet_title)
                .setMessage(message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        boolean deleted = databaseHelper.deleteWallet(targetWallet.getId(), finalFallback.getId());
                        if (deleted) {
                            Toast.makeText(DashboardActivity.this, R.string.wallet_deleted, Toast.LENGTH_SHORT).show();
                            refreshDashboard();
                        } else {
                            Toast.makeText(DashboardActivity.this, R.string.wallet_delete_failed, Toast.LENGTH_LONG).show();
                        }
                    }
                })
                .show();
    }

    private void showBudgetDialog(String initialValue) {
        if (!selectedMonthKey.equals(currentMonthKey)) {
            return;
        }
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_budget, null);
        TextInputLayout tilBudgetInput = dialogView.findViewById(R.id.tilBudgetInput);
        TextInputEditText etBudgetAmount = dialogView.findViewById(R.id.etBudgetAmount);
        etBudgetAmount.setText(initialValue);
        if (initialValue != null && !initialValue.isEmpty()) {
            etBudgetAmount.setSelection(initialValue.length());
        }

        String displayMonth = DateUtils.formatDisplayMonth(selectedMonthKey);
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.dialog_budget_title, displayMonth))
                .setView(dialogView)
                .setPositiveButton(R.string.action_save, null)
                .setNegativeButton(R.string.action_cancel, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        isBudgetDialogOpen = false;
                    }
                })
                .create();

        dialog.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface d) {
                Button saveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
                saveButton.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String rawBudget = etBudgetAmount.getText() != null
                                ? etBudgetAmount.getText().toString()
                                : "";
                        TransactionValidator.ValidationResult result =
                                TransactionValidator.validateBudget(rawBudget);
                        if (!result.isValid()) {
                            String error = (result.getErrorCode() == TransactionValidator.ErrorCode.BUDGET_TOO_LARGE)
                                    ? getString(R.string.error_budget_too_large)
                                    : getString(R.string.error_invalid_budget);
                            tilBudgetInput.setError(error);
                            return;
                        }
                        tilBudgetInput.setError(null);
                        boolean saved = financePreferences.setMonthlyBudget(
                                selectedMonthKey,
                                result.getParsedAmount()
                        );
                        if (!saved) {
                            Toast.makeText(
                                    DashboardActivity.this,
                                    R.string.budget_save_failed,
                                    Toast.LENGTH_LONG
                            ).show();
                            return;
                        }
                        isBudgetDialogOpen = false;
                        dialog.dismiss();
                        Toast.makeText(
                                DashboardActivity.this,
                                R.string.budget_saved,
                                Toast.LENGTH_SHORT
                        ).show();
                        refreshDashboard();
                    }
                });
            }
        });

        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface d) {
                if (!isChangingConfigurations()) {
                    isBudgetDialogOpen = false;
                }
                activeBudgetDialog = null;
                activeBudgetInput = null;
            }
        });

        activeBudgetDialog = dialog;
        activeBudgetInput = etBudgetAmount;
        isBudgetDialogOpen = true;
        dialog.show();
    }

    private void showDeleteConfirmation(Transaction transaction) {
        String amountText = CurrencyUtils.formatVnd(transaction.getAmount());
        String message = getString(R.string.dialog_delete_message_detail, transaction.getDescription(), amountText);
        activeActionDialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_delete_title)
                .setMessage(message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        boolean deleted = databaseHelper.deleteTransaction(transaction.getId());
                        if (deleted) {
                            Toast.makeText(
                                    DashboardActivity.this,
                                    R.string.toast_transaction_deleted,
                                    Toast.LENGTH_SHORT
                            ).show();
                            refreshDashboard();
                        } else {
                            Toast.makeText(
                                    DashboardActivity.this,
                                    R.string.toast_transaction_delete_failed,
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }
                })
                .show();
    }

    private void showSampleDataConfirmation() {
        activeActionDialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_sample_title)
                .setMessage(R.string.dialog_sample_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_confirm, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        ArrayList<Transaction> samples = SampleDataHelper.buildSampleTransactions(
                                DateUtils.getTodayIsoDate()
                        );
                        int insertedCount = 0;
                        for (Transaction sample : samples) {
                            if (databaseHelper.insertTransaction(sample) > 0L) {
                                insertedCount++;
                            }
                        }
                        if (insertedCount == samples.size()) {
                            Toast.makeText(
                                    DashboardActivity.this,
                                    getString(R.string.sample_data_loaded, insertedCount),
                                    Toast.LENGTH_SHORT
                            ).show();
                        } else {
                            Toast.makeText(
                                    DashboardActivity.this,
                                    getString(R.string.sample_data_load_failed, insertedCount),
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                        refreshDashboard();
                    }
                })
                .show();
    }
}
