package com.example.pocketflow.business;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;

public final class TransactionValidator {
    public static final String ERROR_REQUIRED = "required";
    public static final String ERROR_AMOUNT_FORMAT = "amount_format";
    public static final String ERROR_AMOUNT_NOT_POSITIVE = "amount_not_positive";
    public static final String ERROR_TYPE = "type";
    public static final String ERROR_CATEGORY = "category";
    public static final String ERROR_FUTURE_DATE = "future_date";
    public static final String ERROR_DATE_FORMAT = "date_format";
    private static final List<String> INCOME = Arrays.asList("Salary", "Bonus", "Investment", "Other income");
    private static final List<String> EXPENSE = Arrays.asList("Food", "Transportation", "Shopping", "Entertainment", "Bills", "Healthcare", "Education", "Other expenses");
    private TransactionValidator() {}
    public static String validate(String description, String amountText, String type, String category, String date) {
        if (description == null || description.trim().isEmpty() || amountText == null || amountText.trim().isEmpty() || type == null || category == null || date == null || date.trim().isEmpty()) return ERROR_REQUIRED;
        long amount;
        try { amount = Long.parseLong(amountText.trim()); } catch (NumberFormatException e) { return ERROR_AMOUNT_FORMAT; }
        if (amount <= 0) return ERROR_AMOUNT_NOT_POSITIVE;
        if (!("INCOME".equals(type) || "EXPENSE".equals(type))) return ERROR_TYPE;
        if (!("INCOME".equals(type) ? INCOME : EXPENSE).contains(category)) return ERROR_CATEGORY;
        try { if (LocalDate.parse(date).isAfter(LocalDate.now())) return ERROR_FUTURE_DATE; }
        catch (DateTimeParseException e) { return ERROR_DATE_FORMAT; }
        return null;
    }
}
