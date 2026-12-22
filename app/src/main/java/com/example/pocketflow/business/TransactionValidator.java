package com.example.pocketflow.business;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;

public final class TransactionValidator {
    private static final List<String> INCOME = Arrays.asList("Salary", "Bonus", "Investment", "Other income");
    private static final List<String> EXPENSE = Arrays.asList("Food", "Transportation", "Shopping", "Entertainment", "Bills", "Healthcare", "Education", "Other expenses");
    private TransactionValidator() {}
    public static String validate(String description, String amountText, String type, String category, String date) {
        if (description == null || description.trim().isEmpty() || amountText == null || amountText.trim().isEmpty() || type == null || category == null || date == null || date.trim().isEmpty()) return "Vui lòng nhập đầy đủ thông tin.";
        long amount;
        try { amount = Long.parseLong(amountText.trim()); } catch (NumberFormatException e) { return "Số tiền phải là số nguyên hợp lệ."; }
        if (amount <= 0) return "Số tiền phải lớn hơn 0.";
        if (!("INCOME".equals(type) || "EXPENSE".equals(type))) return "Loại giao dịch không hợp lệ.";
        if (!("INCOME".equals(type) ? INCOME : EXPENSE).contains(category)) return "Danh mục không phù hợp với loại giao dịch.";
        try { if (LocalDate.parse(date).isAfter(LocalDate.now())) return "Ngày giao dịch không được ở tương lai."; }
        catch (DateTimeParseException e) { return "Ngày giao dịch không hợp lệ."; }
        return null;
    }
}
