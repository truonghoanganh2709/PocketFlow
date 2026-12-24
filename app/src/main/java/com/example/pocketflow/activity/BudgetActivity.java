package com.example.pocketflow.activity;

import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.pocketflow.R;
import com.example.pocketflow.adapter.CategoryBudgetAdapter;
import com.example.pocketflow.business.FinanceCalculator;
import com.example.pocketflow.business.TransactionValidator;
import com.example.pocketflow.database.TransactionDatabaseHelper;
import com.example.pocketflow.model.Category;
import com.example.pocketflow.model.CategoryBudgetStatus;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.preferences.FinancePreferences;
import com.example.pocketflow.util.BottomNavHelper;
import com.example.pocketflow.util.CurrencyUtils;
import com.example.pocketflow.util.DateUtils;
import com.example.pocketflow.util.EdgeToEdgeUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Map;

/**
 * Màn hình Quản lý ngân sách tháng và ngân sách riêng cho từng danh mục chi tiêu.
 */
public class BudgetActivity extends AppCompatActivity {

    private static final String STATE_SELECTED_MONTH = "state_selected_month";
    private static final String STATE_DIALOG_MODE = "state_dialog_mode"; // "" | "MONTHLY" | "CATEGORY"
    private static final String STATE_DIALOG_CATEGORY = "state_dialog_category";
    private static final String STATE_DIALOG_DRAFT = "state_dialog_draft";

    private static final String MODE_NONE = "";
    private static final String MODE_MONTHLY = "MONTHLY";
    private static final String MODE_CATEGORY = "CATEGORY";

    private TransactionDatabaseHelper databaseHelper;
    private FinancePreferences financePreferences;
    private CategoryBudgetAdapter categoryBudgetAdapter;
    private BottomNavigationView bottomNavigation;

    private TextView tvCurrentMonth;
    private ImageButton btnPrevMonth;
    private ImageButton btnNextMonth;
    private MaterialButton btnBackToCurrentMonth;
    private TextView tvBudgetReadOnlyNote;
    private MaterialButton btnEditBudget;
    private LinearLayout layoutBudgetUnset;
    private LinearLayout layoutBudgetDetails;
    private TextView tvBudgetAmount;
    private TextView tvBudgetSpent;
    private ImageView ivBudgetStatus;
    private TextView tvBudgetRemaining;
    private ProgressBar progressBudget;
    private TextView tvBudgetUsageNote;
    private TextView tvOverBudgetWarning;
    private MaterialCardView cardCategoryAllocation;
    private TextView tvCategoryAllocationSummary;
    private TextView tvCategoryAllocationSub;
    private MaterialButton btnSyncMonthlyBudget;
    private RecyclerView rvCategoryBudgets;

    private String currentMonthKey;
    private String selectedMonthKey;
    private long lastAllocatedCategoryTotal = 0L;

    private AlertDialog activeDialog;
    private TextInputEditText activeDialogInput;
    private String activeDialogMode = MODE_NONE;
    private String activeDialogCategory = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_budget);

        databaseHelper = new TransactionDatabaseHelper(this);
        financePreferences = new FinancePreferences(this);
        currentMonthKey = DateUtils.getCurrentMonthKey();

        if (savedInstanceState != null) {
            String restoredMonth = savedInstanceState.getString(STATE_SELECTED_MONTH, currentMonthKey);
            selectedMonthKey = DateUtils.isValidMonthKey(restoredMonth) ? restoredMonth : currentMonthKey;
        } else {
            String intentMonth = getIntent().getStringExtra(BottomNavHelper.EXTRA_SELECTED_MONTH);
            selectedMonthKey = (DateUtils.isValidMonthKey(intentMonth)
                    && !DateUtils.isAfterMonth(intentMonth, currentMonthKey))
                    ? intentMonth
                    : currentMonthKey;
        }

        bindViews();
        EdgeToEdgeUtils.applySystemBarInsetsWithBottomNav(
                this,
                findViewById(R.id.headerBudget),
                bottomNavigation
        );
        BottomNavHelper.setup(this, bottomNavigation, R.id.nav_budget, new BottomNavHelper.MonthProvider() {
            @Override
            public String getSelectedMonthKey() {
                return selectedMonthKey;
            }
        });

        setupRecyclerView();
        setupListeners();

        if (savedInstanceState != null) {
            String mode = savedInstanceState.getString(STATE_DIALOG_MODE, MODE_NONE);
            String draft = savedInstanceState.getString(STATE_DIALOG_DRAFT, "");
            if (MODE_MONTHLY.equals(mode)) {
                showBudgetDialog(MODE_MONTHLY, "", draft);
            } else if (MODE_CATEGORY.equals(mode)) {
                String categoryCode = savedInstanceState.getString(STATE_DIALOG_CATEGORY, "");
                if (!categoryCode.isEmpty()) {
                    showBudgetDialog(MODE_CATEGORY, categoryCode, draft);
                }
            }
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
        refreshBudgetScreen();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SELECTED_MONTH, selectedMonthKey);
        outState.putString(STATE_DIALOG_MODE, activeDialogMode);
        outState.putString(STATE_DIALOG_CATEGORY, activeDialogCategory);
        if (!MODE_NONE.equals(activeDialogMode)
                && activeDialogInput != null
                && activeDialogInput.getText() != null) {
            outState.putString(STATE_DIALOG_DRAFT, activeDialogInput.getText().toString());
        }
    }

    @Override
    protected void onDestroy() {
        if (activeDialog != null && activeDialog.isShowing()) {
            activeDialog.dismiss();
        }
        databaseHelper.close();
        super.onDestroy();
    }

    private void bindViews() {
        bottomNavigation = findViewById(R.id.bottomNavigation);
        tvCurrentMonth = findViewById(R.id.tvCurrentMonth);
        btnPrevMonth = findViewById(R.id.btnPrevMonth);
        btnNextMonth = findViewById(R.id.btnNextMonth);
        btnBackToCurrentMonth = findViewById(R.id.btnBackToCurrentMonth);
        tvBudgetReadOnlyNote = findViewById(R.id.tvBudgetReadOnlyNote);
        btnEditBudget = findViewById(R.id.btnEditBudget);
        layoutBudgetUnset = findViewById(R.id.layoutBudgetUnset);
        layoutBudgetDetails = findViewById(R.id.layoutBudgetDetails);
        tvBudgetAmount = findViewById(R.id.tvBudgetAmount);
        tvBudgetSpent = findViewById(R.id.tvBudgetSpent);
        ivBudgetStatus = findViewById(R.id.ivBudgetStatus);
        tvBudgetRemaining = findViewById(R.id.tvBudgetRemaining);
        progressBudget = findViewById(R.id.progressBudget);
        tvBudgetUsageNote = findViewById(R.id.tvBudgetUsageNote);
        tvOverBudgetWarning = findViewById(R.id.tvOverBudgetWarning);
        cardCategoryAllocation = findViewById(R.id.cardCategoryAllocation);
        tvCategoryAllocationSummary = findViewById(R.id.tvCategoryAllocationSummary);
        tvCategoryAllocationSub = findViewById(R.id.tvCategoryAllocationSub);
        btnSyncMonthlyBudget = findViewById(R.id.btnSyncMonthlyBudget);
        rvCategoryBudgets = findViewById(R.id.rvCategoryBudgets);
    }

    private void setupRecyclerView() {
        categoryBudgetAdapter = new CategoryBudgetAdapter(new CategoryBudgetAdapter.OnCategoryBudgetClickListener() {
            @Override
            public void onEditCategoryBudget(CategoryBudgetStatus status) {
                String initial = status.isBudgetSet() ? String.valueOf(status.getBudgetAmount()) : "";
                showBudgetDialog(MODE_CATEGORY, status.getCategoryCode(), initial);
            }
        });
        rvCategoryBudgets.setLayoutManager(new LinearLayoutManager(this));
        rvCategoryBudgets.setAdapter(categoryBudgetAdapter);
    }

    private void setupListeners() {
        btnPrevMonth.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedMonthKey = DateUtils.shiftMonthKey(selectedMonthKey, -1);
                refreshBudgetScreen();
            }
        });

        btnNextMonth.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String nextMonth = DateUtils.shiftMonthKey(selectedMonthKey, 1);
                if (!DateUtils.isAfterMonth(nextMonth, currentMonthKey)) {
                    selectedMonthKey = nextMonth;
                    refreshBudgetScreen();
                }
            }
        });

        btnBackToCurrentMonth.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedMonthKey = currentMonthKey;
                refreshBudgetScreen();
            }
        });

        btnEditBudget.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!selectedMonthKey.equals(currentMonthKey)) {
                    return;
                }
                Long existing = financePreferences.getMonthlyBudget(selectedMonthKey);
                String initial = existing != null ? String.valueOf(existing) : "";
                showBudgetDialog(MODE_MONTHLY, "", initial);
            }
        });

        btnSyncMonthlyBudget.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!selectedMonthKey.equals(currentMonthKey)) {
                    return;
                }
                TransactionValidator.ValidationResult result =
                        TransactionValidator.validateBudget(String.valueOf(lastAllocatedCategoryTotal));
                if (!result.isValid()) {
                    Toast.makeText(BudgetActivity.this, R.string.error_budget_too_large, Toast.LENGTH_LONG).show();
                    return;
                }
                boolean saved = financePreferences.setMonthlyBudget(selectedMonthKey, lastAllocatedCategoryTotal);
                if (saved) {
                    Toast.makeText(BudgetActivity.this, R.string.budget_synced_from_categories, Toast.LENGTH_SHORT).show();
                    refreshBudgetScreen();
                } else {
                    Toast.makeText(BudgetActivity.this, R.string.budget_save_failed, Toast.LENGTH_LONG).show();
                }
            }
        });

        FloatingActionButton fabAddBudget = findViewById(R.id.fabAddBudget);
        fabAddBudget.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(BudgetActivity.this, AddEditTransactionActivity.class);
                startActivity(intent);
            }
        });
    }

    private void refreshBudgetScreen() {
        String displayMonth = DateUtils.formatDisplayMonth(selectedMonthKey);
        boolean isViewingCurrentMonth = selectedMonthKey.equals(currentMonthKey);
        tvCurrentMonth.setText(getString(R.string.dashboard_month_label, displayMonth));
        btnNextMonth.setEnabled(!isViewingCurrentMonth);
        btnNextMonth.setAlpha(isViewingCurrentMonth ? 0.35f : 1.0f);
        btnBackToCurrentMonth.setVisibility(isViewingCurrentMonth ? View.GONE : View.VISIBLE);
        tvBudgetReadOnlyNote.setVisibility(isViewingCurrentMonth ? View.GONE : View.VISIBLE);
        btnEditBudget.setEnabled(isViewingCurrentMonth);
        btnEditBudget.setAlpha(isViewingCurrentMonth ? 1.0f : 0.4f);
        categoryBudgetAdapter.setEditable(isViewingCurrentMonth);

        ArrayList<Transaction> allTransactions = databaseHelper.getAllTransactions();
        if (databaseHelper.didLastReadFail()) {
            Toast.makeText(this, R.string.toast_storage_read_failed, Toast.LENGTH_LONG).show();
        }

        ArrayList<Transaction> monthTransactions = FinanceCalculator.filterByMonth(allTransactions, selectedMonthKey);
        long monthExpense = FinanceCalculator.calculateTotalExpense(monthTransactions);
        renderMonthlyBudget(monthExpense);

        Map<String, Long> categoryBudgets = financePreferences.getCategoryBudgetsForMonth(selectedMonthKey);
        renderCategoryAllocationSummary(categoryBudgets, isViewingCurrentMonth);
        ArrayList<CategoryBudgetStatus> statuses = FinanceCalculator.calculateCategoryBudgetStatuses(
                allTransactions,
                selectedMonthKey,
                categoryBudgets
        );
        categoryBudgetAdapter.submitList(statuses);
    }

    private void renderCategoryAllocationSummary(Map<String, Long> categoryBudgets, boolean isCurrentMonth) {
        if (categoryBudgets == null || categoryBudgets.isEmpty()) {
            lastAllocatedCategoryTotal = 0L;
            cardCategoryAllocation.setVisibility(View.GONE);
            return;
        }

        lastAllocatedCategoryTotal = FinanceCalculator.calculateTotalAllocatedCategoryBudget(categoryBudgets);
        cardCategoryAllocation.setVisibility(View.VISIBLE);
        Long monthlyBudget = financePreferences.getMonthlyBudget(selectedMonthKey);

        if (monthlyBudget == null) {
            cardCategoryAllocation.setStrokeColor(ContextCompat.getColor(this, R.color.border_subtle));
            tvCategoryAllocationSummary.setText(getString(
                    R.string.budget_allocated_only,
                    CurrencyUtils.formatVnd(lastAllocatedCategoryTotal)
            ));
            tvCategoryAllocationSummary.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            tvCategoryAllocationSub.setVisibility(View.VISIBLE);
            tvCategoryAllocationSub.setText(R.string.budget_allocation_unset_monthly_hint);
            tvCategoryAllocationSub.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
            btnSyncMonthlyBudget.setText(R.string.budget_sync_set_btn);
            btnSyncMonthlyBudget.setVisibility(isCurrentMonth ? View.VISIBLE : View.GONE);
        } else if (lastAllocatedCategoryTotal > monthlyBudget) {
            long excess = lastAllocatedCategoryTotal - monthlyBudget;
            int warningColor = ContextCompat.getColor(this, R.color.warning_amber);
            cardCategoryAllocation.setStrokeColor(warningColor);
            tvCategoryAllocationSummary.setText(getString(
                    R.string.budget_allocated_with_monthly,
                    CurrencyUtils.formatVnd(lastAllocatedCategoryTotal),
                    CurrencyUtils.formatVnd(monthlyBudget)
            ));
            tvCategoryAllocationSummary.setTextColor(warningColor);
            tvCategoryAllocationSub.setVisibility(View.VISIBLE);
            tvCategoryAllocationSub.setText(getString(
                    R.string.budget_allocation_exceeds_monthly,
                    CurrencyUtils.formatVnd(excess)
            ));
            tvCategoryAllocationSub.setTextColor(warningColor);
            btnSyncMonthlyBudget.setText(R.string.budget_sync_update_btn);
            btnSyncMonthlyBudget.setVisibility(isCurrentMonth ? View.VISIBLE : View.GONE);
        } else {
            long unallocated = monthlyBudget - lastAllocatedCategoryTotal;
            cardCategoryAllocation.setStrokeColor(ContextCompat.getColor(this, R.color.border_subtle));
            tvCategoryAllocationSummary.setText(getString(
                    R.string.budget_allocated_with_monthly,
                    CurrencyUtils.formatVnd(lastAllocatedCategoryTotal),
                    CurrencyUtils.formatVnd(monthlyBudget)
            ));
            tvCategoryAllocationSummary.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            tvCategoryAllocationSub.setVisibility(View.VISIBLE);
            tvCategoryAllocationSub.setText(getString(
                    R.string.budget_unallocated_remaining,
                    CurrencyUtils.formatVnd(unallocated)
            ));
            tvCategoryAllocationSub.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
            btnSyncMonthlyBudget.setVisibility(View.GONE);
        }
    }

    private void renderMonthlyBudget(long monthExpense) {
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
        ivBudgetStatus.setImageResource(isOverBudget ? R.drawable.ic_close : R.drawable.ic_check_circle);
        ImageViewCompat.setImageTintList(ivBudgetStatus, ColorStateList.valueOf(ContextCompat.getColor(
                this,
                isOverBudget ? R.color.expense_red : R.color.primary_green
        )));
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

    private void showBudgetDialog(String mode, String categoryCode, String initialValue) {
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
        boolean isCategory = MODE_CATEGORY.equals(mode);
        String title;
        boolean hasExistingForClear;
        if (isCategory) {
            Category category = Category.fromCode(categoryCode);
            String categoryLabel = category != null ? getString(category.getLabelResId()) : categoryCode;
            title = getString(R.string.dialog_category_budget_title, categoryLabel, displayMonth);
            hasExistingForClear = financePreferences.hasCategoryBudget(selectedMonthKey, categoryCode);
        } else {
            title = getString(R.string.dialog_budget_title, displayMonth);
            hasExistingForClear = financePreferences.hasMonthlyBudget(selectedMonthKey);
        }

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setView(dialogView)
                .setPositiveButton(R.string.action_save, null)
                .setNegativeButton(R.string.action_cancel, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        activeDialogMode = MODE_NONE;
                        activeDialogCategory = "";
                    }
                });

        if (isCategory && hasExistingForClear) {
            builder.setNeutralButton(R.string.action_clear_budget, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    boolean cleared = financePreferences.clearCategoryBudget(selectedMonthKey, categoryCode);
                    activeDialogMode = MODE_NONE;
                    activeDialogCategory = "";
                    if (cleared) {
                        Toast.makeText(BudgetActivity.this, R.string.category_budget_cleared, Toast.LENGTH_SHORT).show();
                        refreshBudgetScreen();
                    } else {
                        Toast.makeText(BudgetActivity.this, R.string.budget_save_failed, Toast.LENGTH_LONG).show();
                    }
                }
            });
        }

        AlertDialog dialog = builder.create();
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

                        boolean saved = isCategory
                                ? financePreferences.setCategoryBudget(selectedMonthKey, categoryCode, result.getParsedAmount())
                                : financePreferences.setMonthlyBudget(selectedMonthKey, result.getParsedAmount());
                        if (!saved) {
                            Toast.makeText(BudgetActivity.this, R.string.budget_save_failed, Toast.LENGTH_LONG).show();
                            return;
                        }
                        activeDialogMode = MODE_NONE;
                        activeDialogCategory = "";
                        dialog.dismiss();
                        Toast.makeText(
                                BudgetActivity.this,
                                isCategory ? R.string.category_budget_saved : R.string.budget_saved,
                                Toast.LENGTH_SHORT
                        ).show();
                        refreshBudgetScreen();
                    }
                });
            }
        });

        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface d) {
                if (!isChangingConfigurations()) {
                    activeDialogMode = MODE_NONE;
                    activeDialogCategory = "";
                }
                activeDialog = null;
                activeDialogInput = null;
            }
        });

        activeDialog = dialog;
        activeDialogInput = etBudgetAmount;
        activeDialogMode = mode;
        activeDialogCategory = categoryCode;
        dialog.show();
    }
}
