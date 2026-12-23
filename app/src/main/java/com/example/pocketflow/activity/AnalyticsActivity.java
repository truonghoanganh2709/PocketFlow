package com.example.pocketflow.activity;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.example.pocketflow.R;
import com.example.pocketflow.business.AnalyticsService;
import com.example.pocketflow.model.AnalyticsFilter;
import com.example.pocketflow.model.AnalyticsResult;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.repository.TransactionRepository;
import com.google.android.material.button.MaterialButtonToggleGroup;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Displays date-filtered summaries, category ranking, chart buckets, and period comparison. */
public class AnalyticsActivity extends AppCompatActivity {
    private TransactionRepository transactions;
    private MaterialButtonToggleGroup typeGroup;
    private MaterialButtonToggleGroup granularityGroup;
    private Button startDateButton;
    private Button endDateButton;
    private TextView incomeTotal;
    private TextView expenseTotal;
    private TextView netTotal;
    private TextView comparison;
    private TextView emptyText;
    private LinearLayout chartList;
    private LinearLayout categoryList;
    private LocalDate startDate;
    private LocalDate endDate;
    private String selectedType = AnalyticsFilter.TYPE_ALL;
    private String selectedGranularity = AnalyticsFilter.DAILY;
    private boolean syncingGroups;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_analytics);
        transactions = new TransactionRepository(this);
        YearMonth currentMonth = YearMonth.now();
        startDate = currentMonth.atDay(1);
        endDate = LocalDate.now();

        typeGroup = findViewById(R.id.analyticsTypeGroup);
        granularityGroup = findViewById(R.id.analyticsGranularityGroup);
        startDateButton = findViewById(R.id.analyticsStartDateButton);
        endDateButton = findViewById(R.id.analyticsEndDateButton);
        incomeTotal = findViewById(R.id.analyticsIncomeTotal);
        expenseTotal = findViewById(R.id.analyticsExpenseTotal);
        netTotal = findViewById(R.id.analyticsNetTotal);
        comparison = findViewById(R.id.analyticsComparison);
        emptyText = findViewById(R.id.analyticsEmptyText);
        chartList = findViewById(R.id.analyticsChartList);
        categoryList = findViewById(R.id.analyticsCategoryList);

        findViewById(R.id.analyticsBackButton).setOnClickListener(view -> finish());
        startDateButton.setOnClickListener(view -> chooseDate(true));
        endDateButton.setOnClickListener(view -> chooseDate(false));
        typeGroup.check(R.id.analyticsAllButton);
        granularityGroup.check(R.id.analyticsDailyButton);
        typeGroup.addOnButtonCheckedListener((group, checkedId, checked) -> {
            if (!checked || syncingGroups) return;
            selectedType = checkedId == R.id.analyticsIncomeButton ? AnalyticsFilter.TYPE_INCOME
                    : checkedId == R.id.analyticsExpenseButton ? AnalyticsFilter.TYPE_EXPENSE
                    : AnalyticsFilter.TYPE_ALL;
            render();
        });
        granularityGroup.addOnButtonCheckedListener((group, checkedId, checked) -> {
            if (!checked || syncingGroups) return;
            selectedGranularity = checkedId == R.id.analyticsWeeklyButton ? AnalyticsFilter.WEEKLY
                    : checkedId == R.id.analyticsMonthlyButton ? AnalyticsFilter.MONTHLY
                    : AnalyticsFilter.DAILY;
            render();
        });
        updateDateButtons();
        render();
    }

    private void chooseDate(boolean choosingStart) {
        LocalDate selected = choosingStart ? startDate : endDate;
        new DatePickerDialog(this, (picker, year, month, day) -> {
            LocalDate chosen = LocalDate.of(year, month + 1, day);
            if (choosingStart) startDate = chosen;
            else endDate = chosen;
            updateDateButtons();
            render();
        }, selected.getYear(), selected.getMonthValue() - 1, selected.getDayOfMonth()).show();
    }

    private void updateDateButtons() {
        startDateButton.setText(getString(R.string.analytics_start_date, startDate.toString()));
        endDateButton.setText(getString(R.string.analytics_end_date, endDate.toString()));
    }

    private void render() {
        try {
            AnalyticsFilter filter = new AnalyticsFilter(startDate, endDate, selectedType,
                    selectedGranularity);
            AnalyticsResult result = new AnalyticsService(transactions).calculate(filter);
            NumberFormat money = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
            money.setMaximumFractionDigits(0);
            incomeTotal.setText(getString(R.string.analytics_income_total) + "\n"
                    + money.format(result.getIncomeTotal()));
            expenseTotal.setText(getString(R.string.analytics_expense_total) + "\n"
                    + money.format(result.getExpenseTotal()));
            netTotal.setText(getString(R.string.analytics_net_total) + ": "
                    + money.format(result.getNetTotal()));
            netTotal.setTextColor(ContextCompat.getColor(this,
                    result.getNetTotal() < 0 ? R.color.danger : R.color.emerald));

            AnalyticsResult.PeriodTotals prior = result.getPreviousPeriod();
            comparison.setText(getString(R.string.analytics_comparison_title) + ": "
                    + getString(R.string.analytics_comparison_value,
                    comparisonText(prior.getIncomeDifference(), prior.getIncomePercentChange(), money),
                    comparisonText(prior.getExpenseDifference(), prior.getExpensePercentChange(), money)));
            if (result.hasTransactions()) {
                renderChart(result.getChartPoints(), money);
            } else {
                chartList.removeAllViews();
            }
            renderCategories(result.getCategoryRanking(), money);
            boolean empty = !result.hasTransactions();
            emptyText.setVisibility(empty ? View.VISIBLE : View.GONE);
            chartList.setVisibility(empty || result.getChartPoints().isEmpty() ? View.GONE : View.VISIBLE);
            findViewById(R.id.analyticsCategoryTitle).setVisibility(
                    result.getCategoryRanking().isEmpty() ? View.GONE : View.VISIBLE);
        } catch (RuntimeException failure) {
            chartList.removeAllViews();
            categoryList.removeAllViews();
            chartList.setVisibility(View.GONE);
            emptyText.setText(R.string.analytics_load_error);
            emptyText.setVisibility(View.VISIBLE);
            Toast.makeText(this, R.string.analytics_load_error, Toast.LENGTH_LONG).show();
        }
    }

    private String comparisonText(long difference, Double percent, NumberFormat money) {
        String text = (difference > 0 ? "+" : "") + money.format(difference);
        return percent == null ? text : text + String.format(Locale.getDefault(), " (%.1f%%)", percent);
    }

    private void renderChart(List<AnalyticsResult.ChartPoint> points, NumberFormat money) {
        chartList.removeAllViews();
        long max = 1;
        for (AnalyticsResult.ChartPoint point : points) {
            max = Math.max(max, Math.max(point.getIncomeTotal(), point.getExpenseTotal()));
        }
        for (AnalyticsResult.ChartPoint point : points) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackground(ContextCompat.getDrawable(this, R.drawable.bg_transaction_card));
            int padding = getResources().getDimensionPixelSize(R.dimen.dashboard_row_padding);
            row.setPadding(padding, padding, padding, padding);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
            rowParams.bottomMargin = getResources().getDimensionPixelSize(R.dimen.dashboard_row_gap);

            TextView label = new TextView(this);
            label.setText(point.getStartDate().toString());
            label.setTextColor(ContextCompat.getColor(this, R.color.navy));
            row.addView(label);
            TextView accessibleSummary = new TextView(this);
            accessibleSummary.setText(getString(R.string.analytics_chart_bucket_description,
                    point.getStartDate(), money.format(point.getIncomeTotal()),
                    money.format(point.getExpenseTotal())));
            accessibleSummary.setContentDescription(accessibleSummary.getText());
            accessibleSummary.setTextColor(ContextCompat.getColor(this, R.color.muted));
            row.addView(accessibleSummary);
            row.addView(bar(point.getIncomeTotal(), max, R.color.emerald,
                    getString(R.string.analytics_income_legend)));
            row.addView(bar(point.getExpenseTotal(), max, R.color.danger,
                    getString(R.string.analytics_expense_legend)));
            chartList.addView(row, rowParams);
        }
    }

    private ProgressBar bar(long amount, long max, int color, String label) {
        ProgressBar progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setProgress((int) Math.round(amount * 100.0 / max));
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(
                ContextCompat.getColor(this, color)));
        progress.setContentDescription(label + ": " + amount);
        progress.setMinimumHeight(getResources().getDimensionPixelSize(R.dimen.analytics_chart_bar_height));
        return progress;
    }

    private void renderCategories(List<AnalyticsResult.CategoryTotal> categories,
            NumberFormat money) {
        categoryList.removeAllViews();
        for (AnalyticsResult.CategoryTotal category : categories) {
            TextView row = new TextView(this);
            row.setText(getString(R.string.analytics_category_value,
                    localizedExpenseCategory(category.getCategory()), money.format(category.getAmount())));
            row.setTextColor(ContextCompat.getColor(this, R.color.navy));
            row.setTextSize(15);
            row.setPadding(12, 12, 12, 12);
            row.setBackground(ContextCompat.getDrawable(this, R.drawable.bg_transaction_card));
            categoryList.addView(row);
        }
    }

    private String localizedExpenseCategory(String category) {
        String[] keys = {"Food", "Transportation", "Shopping", "Entertainment", "Bills",
                "Healthcare", "Education", "Other expenses"};
        String[] labels = getResources().getStringArray(R.array.expense_categories);
        for (int i = 0; i < keys.length; i++) {
            if (keys[i].equals(category)) return labels[i];
        }
        return getString(R.string.category_other);
    }

    @Override
    protected void onDestroy() {
        transactions.close();
        super.onDestroy();
    }
}
