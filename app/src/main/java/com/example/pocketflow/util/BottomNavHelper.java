package com.example.pocketflow.util;

import android.content.Intent;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.pocketflow.R;
import com.example.pocketflow.activity.BudgetActivity;
import com.example.pocketflow.activity.DashboardActivity;
import com.example.pocketflow.activity.StatisticsActivity;
import com.example.pocketflow.activity.TransactionHistoryActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;

/**
 * Điều hướng bằng Intent giữa 4 tab Bottom Navigation (Tổng quan, Thống kê, Ngân sách, Lịch sử).
 */
public final class BottomNavHelper {

    public static final String EXTRA_SELECTED_MONTH = "extra_selected_month";

    public interface MonthProvider {
        String getSelectedMonthKey();
    }

    private BottomNavHelper() {
    }

    public static void setup(
            AppCompatActivity activity,
            BottomNavigationView bottomNav,
            int activeItemId,
            MonthProvider monthProvider
    ) {
        bottomNav.setOnItemSelectedListener(null);
        bottomNav.setSelectedItemId(activeItemId);

        bottomNav.setOnItemSelectedListener(new NavigationBarView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                int itemId = item.getItemId();
                if (itemId == activeItemId) {
                    return true;
                }

                Class<?> targetClass;
                if (itemId == R.id.nav_dashboard) {
                    targetClass = DashboardActivity.class;
                } else if (itemId == R.id.nav_statistics) {
                    targetClass = StatisticsActivity.class;
                } else if (itemId == R.id.nav_budget) {
                    targetClass = BudgetActivity.class;
                } else if (itemId == R.id.nav_history) {
                    targetClass = TransactionHistoryActivity.class;
                } else {
                    return false;
                }

                Intent intent = new Intent(activity, targetClass);
                String selectedMonth = monthProvider != null ? monthProvider.getSelectedMonthKey() : null;
                if (itemId == R.id.nav_history) {
                    if (selectedMonth != null && !selectedMonth.equals(DateUtils.getCurrentMonthKey())) {
                        intent.putExtra(TransactionHistoryActivity.EXTRA_INITIAL_MONTH, selectedMonth);
                    }
                } else if (DateUtils.isValidMonthKey(selectedMonth)) {
                    intent.putExtra(EXTRA_SELECTED_MONTH, selectedMonth);
                }

                if (itemId == R.id.nav_dashboard) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                }

                activity.startActivity(intent);
                activity.overridePendingTransition(0, 0);

                if (!(activity instanceof DashboardActivity)) {
                    activity.finish();
                }
                return true;
            }
        });
    }
}
