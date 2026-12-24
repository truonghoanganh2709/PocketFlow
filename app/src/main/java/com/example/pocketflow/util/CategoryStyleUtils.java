package com.example.pocketflow.util;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;

import com.example.pocketflow.R;
import com.example.pocketflow.model.Category;
import com.example.pocketflow.model.TransactionType;

/**
 * Ánh xạ danh mục / loại giao dịch sang icon, màu nhấn và màu nền mờ theo design system Stitch.
 */
public final class CategoryStyleUtils {

    private CategoryStyleUtils() {
    }

    @DrawableRes
    public static int getIconRes(String categoryCode, String type) {
        if (TransactionType.INCOME.equals(type)) {
            return R.drawable.ic_cat_wallet;
        }
        if (TransactionType.DEBT.equals(type) || TransactionType.LOAN.equals(type)) {
            return R.drawable.ic_cat_swap;
        }
        Category category = Category.fromCode(categoryCode);
        if (category == null) {
            return R.drawable.ic_cat_receipt;
        }
        switch (category) {
            case FOOD:
                return R.drawable.ic_cat_food;
            case TRANSPORT:
                return R.drawable.ic_cat_transport;
            case SHOPPING:
                return R.drawable.ic_cat_shopping;
            case ENTERTAINMENT:
                return R.drawable.ic_cat_entertainment;
            case BILLS:
                return R.drawable.ic_cat_bills;
            case HEALTH:
                return R.drawable.ic_cat_health;
            case EDUCATION:
                return R.drawable.ic_cat_education;
            case SALARY:
            case BONUS:
            case INVESTMENT:
            case OTHER_INCOME:
                return R.drawable.ic_cat_wallet;
            case BORROW_PERSONAL:
            case BORROW_BANK:
            case COLLECT_DEBT:
            case OTHER_DEBT:
            case LEND_PERSONAL:
            case REPAY_DEBT:
            case OTHER_LOAN:
                return R.drawable.ic_cat_swap;
            case OTHER_EXPENSE:
            default:
                return R.drawable.ic_cat_receipt;
        }
    }

    @ColorRes
    public static int getAccentColorRes(String categoryCode, String type) {
        if (Category.COLLECT_DEBT.getCode().equals(categoryCode)) {
            return R.color.primary_green;
        }
        if (Category.REPAY_DEBT.getCode().equals(categoryCode)) {
            return R.color.debt_amber;
        }
        if (TransactionType.INCOME.equals(type)) {
            return R.color.primary_green;
        }
        if (TransactionType.DEBT.equals(type)) {
            return R.color.debt_amber;
        }
        if (TransactionType.LOAN.equals(type)) {
            return R.color.loan_indigo;
        }
        Category category = Category.fromCode(categoryCode);
        if (category == null) {
            return R.color.cat_other;
        }
        switch (category) {
            case FOOD:
                return R.color.cat_food;
            case TRANSPORT:
                return R.color.cat_transport;
            case SHOPPING:
                return R.color.cat_shopping;
            case ENTERTAINMENT:
                return R.color.cat_entertainment;
            case BILLS:
                return R.color.cat_bills;
            case HEALTH:
                return R.color.cat_health;
            case EDUCATION:
                return R.color.cat_education;
            case SALARY:
            case BONUS:
            case INVESTMENT:
            case OTHER_INCOME:
                return R.color.primary_green;
            case BORROW_PERSONAL:
            case BORROW_BANK:
            case COLLECT_DEBT:
            case OTHER_DEBT:
                return R.color.debt_amber;
            case LEND_PERSONAL:
            case REPAY_DEBT:
            case OTHER_LOAN:
                return R.color.loan_indigo;
            case OTHER_EXPENSE:
            default:
                return R.color.cat_other;
        }
    }

    @ColorRes
    public static int getSoftBgColorRes(String categoryCode, String type) {
        if (Category.COLLECT_DEBT.getCode().equals(categoryCode)) {
            return R.color.emerald_soft;
        }
        if (Category.REPAY_DEBT.getCode().equals(categoryCode)) {
            return R.color.debt_amber_soft;
        }
        if (TransactionType.INCOME.equals(type)) {
            return R.color.emerald_soft;
        }
        if (TransactionType.DEBT.equals(type)) {
            return R.color.debt_amber_soft;
        }
        if (TransactionType.LOAN.equals(type)) {
            return R.color.loan_indigo_soft;
        }
        Category category = Category.fromCode(categoryCode);
        if (category == null) {
            return R.color.cat_other_soft;
        }
        switch (category) {
            case FOOD:
                return R.color.cat_food_soft;
            case TRANSPORT:
                return R.color.cat_transport_soft;
            case SHOPPING:
                return R.color.cat_shopping_soft;
            case ENTERTAINMENT:
                return R.color.cat_entertainment_soft;
            case BILLS:
                return R.color.cat_bills_soft;
            case HEALTH:
                return R.color.cat_health_soft;
            case EDUCATION:
                return R.color.cat_education_soft;
            case SALARY:
            case BONUS:
            case INVESTMENT:
            case OTHER_INCOME:
                return R.color.emerald_soft;
            case BORROW_PERSONAL:
            case BORROW_BANK:
            case COLLECT_DEBT:
            case OTHER_DEBT:
                return R.color.debt_amber_soft;
            case LEND_PERSONAL:
            case REPAY_DEBT:
            case OTHER_LOAN:
                return R.color.loan_indigo_soft;
            case OTHER_EXPENSE:
            default:
                return R.color.cat_other_soft;
        }
    }
}
