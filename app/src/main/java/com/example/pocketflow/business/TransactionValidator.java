package com.example.pocketflow.business;

import com.example.pocketflow.model.Category;
import com.example.pocketflow.model.TransactionType;
import com.example.pocketflow.model.Wallet;
import com.example.pocketflow.model.WalletType;
import com.example.pocketflow.util.DateUtils;

import java.util.List;
import java.util.Locale;

/**
 * Kiểm tra hợp lệ dữ liệu đầu vào cho giao dịch, ngân sách tháng và ví tiền.
 */
public final class TransactionValidator {
    public static final int MAX_DESCRIPTION_LENGTH = 100;
    public static final int MAX_WALLET_NAME_LENGTH = 50;
    public static final long MAX_AMOUNT = 999_999_999_999L;

    public enum ErrorField {
        NONE,
        DESCRIPTION,
        AMOUNT,
        TYPE,
        CATEGORY,
        DATE,
        BUDGET,
        WALLET_NAME,
        WALLET_TYPE,
        WALLET_BALANCE
    }

    public enum ErrorCode {
        NONE,
        EMPTY_DESCRIPTION,
        DESCRIPTION_TOO_LONG,
        EMPTY_AMOUNT,
        INVALID_AMOUNT,
        AMOUNT_NOT_POSITIVE,
        AMOUNT_TOO_LARGE,
        INVALID_TYPE,
        EMPTY_CATEGORY,
        INVALID_CATEGORY_FOR_TYPE,
        INVALID_DATE,
        FUTURE_DATE,
        EMPTY_BUDGET,
        INVALID_BUDGET,
        NEGATIVE_BUDGET,
        BUDGET_TOO_LARGE,
        EMPTY_WALLET_NAME,
        WALLET_NAME_TOO_LONG,
        DUPLICATE_WALLET_NAME,
        INVALID_WALLET_TYPE,
        INVALID_WALLET_BALANCE,
        NEGATIVE_WALLET_BALANCE,
        WALLET_BALANCE_TOO_LARGE
    }

    public static final class ValidationResult {
        private final boolean valid;
        private final ErrorField field;
        private final ErrorCode errorCode;
        private final long parsedAmount;

        private ValidationResult(boolean valid, ErrorField field, ErrorCode errorCode, long parsedAmount) {
            this.valid = valid;
            this.field = field;
            this.errorCode = errorCode;
            this.parsedAmount = parsedAmount;
        }

        public static ValidationResult ok(long parsedAmount) {
            return new ValidationResult(true, ErrorField.NONE, ErrorCode.NONE, parsedAmount);
        }

        public static ValidationResult error(ErrorField field, ErrorCode errorCode) {
            return new ValidationResult(false, field, errorCode, 0L);
        }

        public boolean isValid() {
            return valid;
        }

        public ErrorField getField() {
            return field;
        }

        public ErrorCode getErrorCode() {
            return errorCode;
        }

        public long getParsedAmount() {
            return parsedAmount;
        }
    }

    private TransactionValidator() {
    }

    public static ValidationResult validateTransaction(
            String description,
            String rawAmount,
            String type,
            String category,
            String isoDate,
            String todayIsoDate
    ) {
        String trimmedDesc = description == null ? "" : description.trim();
        if (trimmedDesc.isEmpty()) {
            return ValidationResult.error(ErrorField.DESCRIPTION, ErrorCode.EMPTY_DESCRIPTION);
        }
        if (trimmedDesc.length() > MAX_DESCRIPTION_LENGTH) {
            return ValidationResult.error(ErrorField.DESCRIPTION, ErrorCode.DESCRIPTION_TOO_LONG);
        }

        String trimmedAmount = rawAmount == null ? "" : rawAmount.trim();
        if (trimmedAmount.isEmpty()) {
            return ValidationResult.error(ErrorField.AMOUNT, ErrorCode.EMPTY_AMOUNT);
        }
        long amount;
        try {
            amount = Long.parseLong(trimmedAmount);
        } catch (NumberFormatException e) {
            if (isSignedDigitString(trimmedAmount)) {
                if (trimmedAmount.startsWith("-")) {
                    return ValidationResult.error(ErrorField.AMOUNT, ErrorCode.AMOUNT_NOT_POSITIVE);
                }
                return ValidationResult.error(ErrorField.AMOUNT, ErrorCode.AMOUNT_TOO_LARGE);
            }
            return ValidationResult.error(ErrorField.AMOUNT, ErrorCode.INVALID_AMOUNT);
        }
        if (amount <= 0L) {
            return ValidationResult.error(ErrorField.AMOUNT, ErrorCode.AMOUNT_NOT_POSITIVE);
        }
        if (amount > MAX_AMOUNT) {
            return ValidationResult.error(ErrorField.AMOUNT, ErrorCode.AMOUNT_TOO_LARGE);
        }

        if (!TransactionType.isValidType(type)) {
            return ValidationResult.error(ErrorField.TYPE, ErrorCode.INVALID_TYPE);
        }

        String trimmedCategory = category == null ? "" : category.trim();
        if (trimmedCategory.isEmpty()) {
            return ValidationResult.error(ErrorField.CATEGORY, ErrorCode.EMPTY_CATEGORY);
        }
        if (!Category.isValidCategoryForType(type, trimmedCategory)) {
            return ValidationResult.error(ErrorField.CATEGORY, ErrorCode.INVALID_CATEGORY_FOR_TYPE);
        }

        if (DateUtils.parseIsoDateParts(isoDate) == null || DateUtils.parseIsoDateParts(todayIsoDate) == null) {
            return ValidationResult.error(ErrorField.DATE, ErrorCode.INVALID_DATE);
        }
        if (DateUtils.isFutureDate(isoDate, todayIsoDate)) {
            return ValidationResult.error(ErrorField.DATE, ErrorCode.FUTURE_DATE);
        }

        return ValidationResult.ok(amount);
    }

    public static ValidationResult validateBudget(String rawBudget) {
        String trimmedBudget = rawBudget == null ? "" : rawBudget.trim();
        if (trimmedBudget.isEmpty()) {
            return ValidationResult.error(ErrorField.BUDGET, ErrorCode.EMPTY_BUDGET);
        }
        long budget;
        try {
            budget = Long.parseLong(trimmedBudget);
        } catch (NumberFormatException e) {
            if (isSignedDigitString(trimmedBudget)) {
                if (trimmedBudget.startsWith("-")) {
                    return ValidationResult.error(ErrorField.BUDGET, ErrorCode.NEGATIVE_BUDGET);
                }
                return ValidationResult.error(ErrorField.BUDGET, ErrorCode.BUDGET_TOO_LARGE);
            }
            return ValidationResult.error(ErrorField.BUDGET, ErrorCode.INVALID_BUDGET);
        }
        if (budget < 0L) {
            return ValidationResult.error(ErrorField.BUDGET, ErrorCode.NEGATIVE_BUDGET);
        }
        if (budget > MAX_AMOUNT) {
            return ValidationResult.error(ErrorField.BUDGET, ErrorCode.BUDGET_TOO_LARGE);
        }
        return ValidationResult.ok(budget);
    }

    public static ValidationResult validateWallet(String name, String walletType, String rawInitialBalance) {
        String trimmedName = name == null ? "" : name.trim().replaceAll("\\s+", " ");
        if (trimmedName.isEmpty()) {
            return ValidationResult.error(ErrorField.WALLET_NAME, ErrorCode.EMPTY_WALLET_NAME);
        }
        if (trimmedName.length() > MAX_WALLET_NAME_LENGTH) {
            return ValidationResult.error(ErrorField.WALLET_NAME, ErrorCode.WALLET_NAME_TOO_LONG);
        }
        if (!WalletType.isValidCode(walletType)) {
            return ValidationResult.error(ErrorField.WALLET_TYPE, ErrorCode.INVALID_WALLET_TYPE);
        }

        String trimmedBalance = rawInitialBalance == null ? "" : rawInitialBalance.trim();
        if (trimmedBalance.isEmpty()) {
            return ValidationResult.ok(0L);
        }
        long balance;
        try {
            balance = Long.parseLong(trimmedBalance);
        } catch (NumberFormatException e) {
            if (isSignedDigitString(trimmedBalance)) {
                if (trimmedBalance.startsWith("-")) {
                    return ValidationResult.error(ErrorField.WALLET_BALANCE, ErrorCode.NEGATIVE_WALLET_BALANCE);
                }
                return ValidationResult.error(ErrorField.WALLET_BALANCE, ErrorCode.WALLET_BALANCE_TOO_LARGE);
            }
            return ValidationResult.error(ErrorField.WALLET_BALANCE, ErrorCode.INVALID_WALLET_BALANCE);
        }
        if (balance < 0L) {
            return ValidationResult.error(ErrorField.WALLET_BALANCE, ErrorCode.NEGATIVE_WALLET_BALANCE);
        }
        if (balance > MAX_AMOUNT) {
            return ValidationResult.error(ErrorField.WALLET_BALANCE, ErrorCode.WALLET_BALANCE_TOO_LARGE);
        }
        return ValidationResult.ok(balance);
    }

    public static ValidationResult validateWallet(
            String name,
            String walletType,
            String rawInitialBalance,
            List<Wallet> existingWallets,
            long excludeWalletId
    ) {
        ValidationResult base = validateWallet(name, walletType, rawInitialBalance);
        if (!base.isValid()) {
            return base;
        }
        if (isWalletNameDuplicate(name, existingWallets, excludeWalletId)) {
            return ValidationResult.error(ErrorField.WALLET_NAME, ErrorCode.DUPLICATE_WALLET_NAME);
        }
        return base;
    }

    public static String normalizeWalletName(String name) {
        if (name == null) {
            return "";
        }
        return name.trim().replaceAll("\\s+", " ").toLowerCase(Locale.forLanguageTag("vi"));
    }

    public static boolean isWalletNameDuplicate(
            String candidateName,
            List<Wallet> existingWallets,
            long excludeWalletId
    ) {
        String normalizedCandidate = normalizeWalletName(candidateName);
        if (normalizedCandidate.isEmpty() || existingWallets == null) {
            return false;
        }
        for (Wallet wallet : existingWallets) {
            if (wallet == null || wallet.getId() == excludeWalletId) {
                continue;
            }
            if (normalizedCandidate.equals(normalizeWalletName(wallet.getName()))) {
                return true;
            }
        }
        return false;
    }

    public static String suggestUniqueWalletName(String baseName, List<Wallet> existingWallets) {
        String cleanBase = baseName == null ? "" : baseName.trim().replaceAll("\\s+", " ");
        if (cleanBase.isEmpty() || !isWalletNameDuplicate(cleanBase, existingWallets, -1L)) {
            return cleanBase;
        }
        int suffix = 2;
        while (true) {
            String suffixStr = " " + suffix;
            String truncatedBase = cleanBase.length() + suffixStr.length() > MAX_WALLET_NAME_LENGTH
                    ? cleanBase.substring(0, MAX_WALLET_NAME_LENGTH - suffixStr.length()).trim()
                    : cleanBase;
            String candidate = truncatedBase + suffixStr;
            if (!isWalletNameDuplicate(candidate, existingWallets, -1L)) {
                return candidate;
            }
            suffix++;
        }
    }

    public static ValidationResult validateActualWalletBalance(String rawActualBalance) {
        String trimmed = rawActualBalance == null ? "" : rawActualBalance.trim();
        if (trimmed.isEmpty()) {
            return ValidationResult.error(ErrorField.WALLET_BALANCE, ErrorCode.INVALID_WALLET_BALANCE);
        }
        long value;
        try {
            value = Long.parseLong(trimmed);
        } catch (NumberFormatException e) {
            if (isSignedDigitString(trimmed)) {
                return ValidationResult.error(ErrorField.WALLET_BALANCE, ErrorCode.WALLET_BALANCE_TOO_LARGE);
            }
            return ValidationResult.error(ErrorField.WALLET_BALANCE, ErrorCode.INVALID_WALLET_BALANCE);
        }
        if (value > MAX_AMOUNT || value < -MAX_AMOUNT) {
            return ValidationResult.error(ErrorField.WALLET_BALANCE, ErrorCode.WALLET_BALANCE_TOO_LARGE);
        }
        return ValidationResult.ok(value);
    }

    private static boolean isSignedDigitString(String value) {
        if (value.isEmpty()) {
            return false;
        }
        int start = 0;
        if (value.charAt(0) == '-' || value.charAt(0) == '+') {
            if (value.length() == 1) {
                return false;
            }
            start = 1;
        }
        for (int i = start; i < value.length(); i++) {
            if (!Character.isDigit(value.charAt(i))) {
                return false;
            }
        }
        return true;
    }
}
