package com.example.pocketflow.model;

import androidx.annotation.StringRes;

import com.example.pocketflow.R;

import java.util.ArrayList;

/**
 * Danh mục cố định cho giao dịch Thu nhập và Chi tiêu.
 */
public enum Category {
    // Income categories
    SALARY("SALARY", TransactionType.INCOME, R.string.cat_salary),
    BONUS("BONUS", TransactionType.INCOME, R.string.cat_bonus),
    INVESTMENT("INVESTMENT", TransactionType.INCOME, R.string.cat_investment),
    OTHER_INCOME("OTHER_INCOME", TransactionType.INCOME, R.string.cat_other_income),

    // Expense categories
    FOOD("FOOD", TransactionType.EXPENSE, R.string.cat_food),
    TRANSPORT("TRANSPORT", TransactionType.EXPENSE, R.string.cat_transport),
    SHOPPING("SHOPPING", TransactionType.EXPENSE, R.string.cat_shopping),
    ENTERTAINMENT("ENTERTAINMENT", TransactionType.EXPENSE, R.string.cat_entertainment),
    BILLS("BILLS", TransactionType.EXPENSE, R.string.cat_bills),
    HEALTH("HEALTH", TransactionType.EXPENSE, R.string.cat_health),
    EDUCATION("EDUCATION", TransactionType.EXPENSE, R.string.cat_education),
    OTHER_EXPENSE("OTHER_EXPENSE", TransactionType.EXPENSE, R.string.cat_other_expense),

    // Debt categories (Đi vay / Thu nợ)
    BORROW_PERSONAL("BORROW_PERSONAL", TransactionType.DEBT, R.string.cat_borrow_personal),
    BORROW_BANK("BORROW_BANK", TransactionType.DEBT, R.string.cat_borrow_bank),
    COLLECT_DEBT("COLLECT_DEBT", TransactionType.DEBT, R.string.cat_collect_debt),
    OTHER_DEBT("OTHER_DEBT", TransactionType.DEBT, R.string.cat_other_debt),

    // Loan categories (Cho vay / Trả nợ)
    LEND_PERSONAL("LEND_PERSONAL", TransactionType.LOAN, R.string.cat_lend_personal),
    REPAY_DEBT("REPAY_DEBT", TransactionType.LOAN, R.string.cat_repay_debt),
    OTHER_LOAN("OTHER_LOAN", TransactionType.LOAN, R.string.cat_other_loan);

    private final String code;
    private final String type;
    @StringRes
    private final int labelResId;

    Category(String code, String type, @StringRes int labelResId) {
        this.code = code;
        this.type = type;
        this.labelResId = labelResId;
    }

    public String getCode() {
        return code;
    }

    public String getType() {
        return type;
    }

    @StringRes
    public int getLabelResId() {
        return labelResId;
    }

    public static ArrayList<Category> getCategoriesForType(String type) {
        ArrayList<Category> result = new ArrayList<>();
        for (Category category : values()) {
            if (category.type.equals(type)) {
                result.add(category);
            }
        }
        return result;
    }

    /**
     * Danh mục hiển thị khi tạo/sửa giao dịch: ẩn REPAY_DEBT và COLLECT_DEBT
     * trừ khi người dùng đang mở chỉnh sửa đúng giao dịch tất toán đó.
     */
    public static ArrayList<Category> getSelectableCategoriesForType(String type, String preferredCategoryCode) {
        ArrayList<Category> result = new ArrayList<>();
        for (Category category : values()) {
            if (!category.type.equals(type)) {
                continue;
            }
            if (isSettlementCategory(category.code) && !category.code.equals(preferredCategoryCode)) {
                continue;
            }
            result.add(category);
        }
        return result;
    }

    public static Category fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (Category category : values()) {
            if (category.code.equals(code)) {
                return category;
            }
        }
        return null;
    }

    public static boolean isValidCategoryForType(String type, String code) {
        Category category = fromCode(code);
        return category != null && category.type.equals(type);
    }

    public static boolean isSettlementCategory(String code) {
        return REPAY_DEBT.code.equals(code) || COLLECT_DEBT.code.equals(code);
    }
}
