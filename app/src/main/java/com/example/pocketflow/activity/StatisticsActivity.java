package com.example.pocketflow.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.pocketflow.R;
import com.example.pocketflow.adapter.CategorySummaryAdapter;
import com.example.pocketflow.business.FinanceCalculator;
import com.example.pocketflow.database.TransactionDatabaseHelper;
import com.example.pocketflow.model.Category;
import com.example.pocketflow.model.DailyPoint;
import com.example.pocketflow.model.DashboardSummary;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.model.TransactionType;
import com.example.pocketflow.util.BottomNavHelper;
import com.example.pocketflow.util.CurrencyUtils;
import com.example.pocketflow.util.DateUtils;
import com.example.pocketflow.util.EdgeToEdgeUtils;
import com.example.pocketflow.view.FinanceLineChartView;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

/**
 * Màn hình Thống kê: biểu đồ đường Thu/Chi riêng biệt, khoản chi lớn nhất và chi theo danh mục.
 */
public class StatisticsActivity extends AppCompatActivity {

    private static final String STATE_SELECTED_MONTH = "state_selected_month";
    private static final String STATE_CHART_TYPE = "state_chart_type";

    private TransactionDatabaseHelper databaseHelper;
    private CategorySummaryAdapter categoryAdapter;
    private BottomNavigationView bottomNavigation;

    private TextView tvCurrentMonth;
    private ImageButton btnPrevMonth;
    private ImageButton btnNextMonth;
    private MaterialButton btnBackToCurrentMonth;
    private ChipGroup chipGroupChartTab;
    private TextView tvChartSummary;
    private FinanceLineChartView lineChartIncome;
    private FinanceLineChartView lineChartExpense;
    private TextView tvLargestExpenseEmpty;
    private ConstraintLayout layoutLargestExpenseContent;
    private TextView tvLargestExpenseDesc;
    private TextView tvLargestExpenseMeta;
    private TextView tvLargestExpenseAmount;
    private TextView tvCategoryEmpty;
    private RecyclerView rvCategorySummary;

    private String currentMonthKey;
    private String selectedMonthKey;
    private String selectedChartType = TransactionType.INCOME;
    private long lastIncomeTotal = 0L;
    private long lastExpenseTotal = 0L;
    private boolean isUpdatingChartChip = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statistics);

        databaseHelper = new TransactionDatabaseHelper(this);
        currentMonthKey = DateUtils.getCurrentMonthKey();

        if (savedInstanceState != null) {
            String restoredMonth = savedInstanceState.getString(STATE_SELECTED_MONTH, currentMonthKey);
            selectedMonthKey = DateUtils.isValidMonthKey(restoredMonth) ? restoredMonth : currentMonthKey;
            String restoredChart = savedInstanceState.getString(STATE_CHART_TYPE, TransactionType.INCOME);
            selectedChartType = TransactionType.isValidType(restoredChart)
                    ? restoredChart
                    : TransactionType.INCOME;
        } else {
            String intentMonth = getIntent().getStringExtra(BottomNavHelper.EXTRA_SELECTED_MONTH);
            selectedMonthKey = (DateUtils.isValidMonthKey(intentMonth)
                    && !DateUtils.isAfterMonth(intentMonth, currentMonthKey))
                    ? intentMonth
                    : currentMonthKey;
            selectedChartType = TransactionType.INCOME;
        }

        bindViews();
        EdgeToEdgeUtils.applySystemBarInsetsWithBottomNav(
                this,
                findViewById(R.id.headerStatistics),
                bottomNavigation
        );
        BottomNavHelper.setup(this, bottomNavigation, R.id.nav_statistics, new BottomNavHelper.MonthProvider() {
            @Override
            public String getSelectedMonthKey() {
                return selectedMonthKey;
            }
        });

        setupCharts();
        setupRecyclerView();
        applyChartTabSelection(selectedChartType);
        setupListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        currentMonthKey = DateUtils.getCurrentMonthKey();
        if (!DateUtils.isValidMonthKey(selectedMonthKey)
                || DateUtils.isAfterMonth(selectedMonthKey, currentMonthKey)) {
            selectedMonthKey = currentMonthKey;
        }
        refreshStatistics();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SELECTED_MONTH, selectedMonthKey);
        outState.putString(STATE_CHART_TYPE, selectedChartType);
    }

    @Override
    protected void onDestroy() {
        databaseHelper.close();
        super.onDestroy();
    }

    private void bindViews() {
        bottomNavigation = findViewById(R.id.bottomNavigation);
        tvCurrentMonth = findViewById(R.id.tvCurrentMonth);
        btnPrevMonth = findViewById(R.id.btnPrevMonth);
        btnNextMonth = findViewById(R.id.btnNextMonth);
        btnBackToCurrentMonth = findViewById(R.id.btnBackToCurrentMonth);
        chipGroupChartTab = findViewById(R.id.chipGroupChartTab);
        tvChartSummary = findViewById(R.id.tvChartSummary);
        lineChartIncome = findViewById(R.id.lineChartIncome);
        lineChartExpense = findViewById(R.id.lineChartExpense);
        tvLargestExpenseEmpty = findViewById(R.id.tvLargestExpenseEmpty);
        layoutLargestExpenseContent = findViewById(R.id.layoutLargestExpenseContent);
        tvLargestExpenseDesc = findViewById(R.id.tvLargestExpenseDesc);
        tvLargestExpenseMeta = findViewById(R.id.tvLargestExpenseMeta);
        tvLargestExpenseAmount = findViewById(R.id.tvLargestExpenseAmount);
        tvCategoryEmpty = findViewById(R.id.tvCategoryEmpty);
        rvCategorySummary = findViewById(R.id.rvCategorySummary);
    }

    private void setupCharts() {
        lineChartIncome.setChartStyle(
                ContextCompat.getColor(this, R.color.primary_green),
                0x4422C55E,
                0x0022C55E,
                getString(R.string.chart_empty_income)
        );
        lineChartExpense.setChartStyle(
                ContextCompat.getColor(this, R.color.expense_red),
                0x44EF4444,
                0x00EF4444,
                getString(R.string.chart_empty_expense)
        );

        FinanceLineChartView.OnPointSelectedListener listener = new FinanceLineChartView.OnPointSelectedListener() {
            @Override
            public void onPointSelected(DailyPoint point) {
                String dateDisplay = DateUtils.formatDisplayDate(point.getIsoDate());
                String amountDisplay = CurrencyUtils.formatVnd(point.getTotalAmount());
                tvChartSummary.setText(getString(R.string.chart_point_detail, dateDisplay, amountDisplay));
                int colorRes = TransactionType.INCOME.equals(selectedChartType)
                        ? R.color.emerald
                        : R.color.expense_red;
                tvChartSummary.setTextColor(ContextCompat.getColor(StatisticsActivity.this, colorRes));
            }
        };
        lineChartIncome.setOnPointSelectedListener(listener);
        lineChartExpense.setOnPointSelectedListener(listener);
    }

    private void setupRecyclerView() {
        categoryAdapter = new CategorySummaryAdapter();
        rvCategorySummary.setLayoutManager(new LinearLayoutManager(this));
        rvCategorySummary.setAdapter(categoryAdapter);
    }

    private void applyChartTabSelection(String chartType) {
        isUpdatingChartChip = true;
        if (TransactionType.EXPENSE.equals(chartType)) {
            chipGroupChartTab.check(R.id.chipChartExpense);
            lineChartIncome.setVisibility(View.GONE);
            lineChartExpense.setVisibility(View.VISIBLE);
        } else {
            chipGroupChartTab.check(R.id.chipChartIncome);
            lineChartIncome.setVisibility(View.VISIBLE);
            lineChartExpense.setVisibility(View.GONE);
        }
        isUpdatingChartChip = false;
    }

    private void setupListeners() {
        btnPrevMonth.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedMonthKey = DateUtils.shiftMonthKey(selectedMonthKey, -1);
                refreshStatistics();
            }
        });

        btnNextMonth.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String nextMonth = DateUtils.shiftMonthKey(selectedMonthKey, 1);
                if (!DateUtils.isAfterMonth(nextMonth, currentMonthKey)) {
                    selectedMonthKey = nextMonth;
                    refreshStatistics();
                }
            }
        });

        btnBackToCurrentMonth.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedMonthKey = currentMonthKey;
                refreshStatistics();
            }
        });

        chipGroupChartTab.setOnCheckedStateChangeListener(new ChipGroup.OnCheckedStateChangeListener() {
            @Override
            public void onCheckedChanged(@NonNull ChipGroup group, @NonNull List<Integer> checkedIds) {
                if (isUpdatingChartChip || checkedIds.isEmpty()) {
                    return;
                }
                int checkedId = checkedIds.get(0);
                selectedChartType = (checkedId == R.id.chipChartExpense)
                        ? TransactionType.EXPENSE
                        : TransactionType.INCOME;
                applyChartTabSelection(selectedChartType);
                updateChartSummaryText();
            }
        });

        FloatingActionButton fabAddStats = findViewById(R.id.fabAddStats);
        fabAddStats.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(StatisticsActivity.this, AddEditTransactionActivity.class);
                startActivity(intent);
            }
        });
    }

    private void refreshStatistics() {
        String displayMonth = DateUtils.formatDisplayMonth(selectedMonthKey);
        boolean isViewingCurrentMonth = selectedMonthKey.equals(currentMonthKey);
        tvCurrentMonth.setText(getString(R.string.dashboard_month_label, displayMonth));
        btnNextMonth.setEnabled(!isViewingCurrentMonth);
        btnNextMonth.setAlpha(isViewingCurrentMonth ? 0.35f : 1.0f);
        btnBackToCurrentMonth.setVisibility(isViewingCurrentMonth ? View.GONE : View.VISIBLE);

        ArrayList<Transaction> allTransactions = databaseHelper.getAllTransactions();
        if (databaseHelper.didLastReadFail()) {
            Toast.makeText(this, R.string.toast_storage_read_failed, Toast.LENGTH_LONG).show();
        }

        DashboardSummary summary = FinanceCalculator.calculateDashboardSummary(
                allTransactions,
                selectedMonthKey,
                0
        );
        lastIncomeTotal = summary.getTotalIncome();
        lastExpenseTotal = summary.getTotalExpense();

        ArrayList<DailyPoint> incomeSeries = FinanceCalculator.calculateDailySeries(
                allTransactions,
                selectedMonthKey,
                TransactionType.INCOME
        );
        ArrayList<DailyPoint> expenseSeries = FinanceCalculator.calculateDailySeries(
                allTransactions,
                selectedMonthKey,
                TransactionType.EXPENSE
        );
        lineChartIncome.setData(incomeSeries);
        lineChartExpense.setData(expenseSeries);
        applyChartTabSelection(selectedChartType);
        updateChartSummaryText();

        renderLargestExpense(summary.getLargestExpense());
        renderCategorySummaries(summary);
    }

    private void updateChartSummaryText() {
        String displayMonth = DateUtils.formatDisplayMonth(selectedMonthKey);
        if (TransactionType.EXPENSE.equals(selectedChartType)) {
            tvChartSummary.setText(getString(
                    R.string.chart_summary_expense,
                    displayMonth,
                    CurrencyUtils.formatVnd(lastExpenseTotal)
            ));
            tvChartSummary.setTextColor(ContextCompat.getColor(this, R.color.expense_red));
        } else {
            tvChartSummary.setText(getString(
                    R.string.chart_summary_income,
                    displayMonth,
                    CurrencyUtils.formatVnd(lastIncomeTotal)
            ));
            tvChartSummary.setTextColor(ContextCompat.getColor(this, R.color.emerald));
        }
    }

    private void renderLargestExpense(Transaction largestExpense) {
        if (largestExpense == null) {
            tvLargestExpenseEmpty.setVisibility(View.VISIBLE);
            layoutLargestExpenseContent.setVisibility(View.GONE);
            return;
        }
        tvLargestExpenseEmpty.setVisibility(View.GONE);
        layoutLargestExpenseContent.setVisibility(View.VISIBLE);

        tvLargestExpenseDesc.setText(largestExpense.getDescription());
        Category category = Category.fromCode(largestExpense.getCategory());
        String categoryLabel = category != null
                ? getString(category.getLabelResId())
                : largestExpense.getCategory();
        String dateLabel = DateUtils.formatDisplayDate(largestExpense.getDate());
        tvLargestExpenseMeta.setText(getString(R.string.transaction_meta_format, categoryLabel, dateLabel));
        tvLargestExpenseAmount.setText(CurrencyUtils.formatVnd(largestExpense.getAmount()));
    }

    private void renderCategorySummaries(DashboardSummary summary) {
        if (summary.getCategorySummaries().isEmpty()) {
            tvCategoryEmpty.setVisibility(View.VISIBLE);
            rvCategorySummary.setVisibility(View.GONE);
        } else {
            tvCategoryEmpty.setVisibility(View.GONE);
            rvCategorySummary.setVisibility(View.VISIBLE);
            categoryAdapter.submitList(summary.getCategorySummaries());
        }
    }
}
