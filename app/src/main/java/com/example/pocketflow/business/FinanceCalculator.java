package com.example.pocketflow.business;

import com.example.pocketflow.model.Category;
import com.example.pocketflow.model.CategoryBudgetStatus;
import com.example.pocketflow.model.CategorySummary;
import com.example.pocketflow.model.DailyPoint;
import com.example.pocketflow.model.DashboardSummary;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.model.TransactionType;
import com.example.pocketflow.model.Wallet;
import com.example.pocketflow.model.WalletSummary;
import com.example.pocketflow.util.DateUtils;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Xử lý lọc, tìm kiếm, sắp xếp và tính toán thống kê tài chính, ví tiền trên ArrayList<Transaction>.
 */
public final class FinanceCalculator {

    private static final Pattern DIACRITICS_PATTERN = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

    private FinanceCalculator() {
    }

    public static ArrayList<Transaction> filterByMonth(ArrayList<Transaction> all, String yearMonth) {
        ArrayList<Transaction> result = new ArrayList<>();
        if (all == null || yearMonth == null || yearMonth.isEmpty()) {
            return result;
        }
        String prefix = yearMonth + "-";
        for (Transaction transaction : all) {
            if (transaction != null && transaction.getDate() != null
                    && transaction.getDate().startsWith(prefix)) {
                result.add(transaction);
            }
        }
        return result;
    }

    public static ArrayList<Transaction> filterByType(ArrayList<Transaction> all, String filter) {
        ArrayList<Transaction> result = new ArrayList<>();
        if (all == null) {
            return result;
        }
        if (filter == null || TransactionType.FILTER_ALL.equals(filter)) {
            result.addAll(all);
            return result;
        }
        for (Transaction transaction : all) {
            if (transaction != null && filter.equals(transaction.getType())) {
                result.add(transaction);
            }
        }
        return result;
    }

    public static ArrayList<Transaction> sortNewestFirst(ArrayList<Transaction> list) {
        ArrayList<Transaction> sorted = new ArrayList<>();
        if (list != null) {
            sorted.addAll(list);
        }
        Collections.sort(sorted, new Comparator<Transaction>() {
            @Override
            public int compare(Transaction a, Transaction b) {
                String dateA = a != null && a.getDate() != null ? a.getDate() : "";
                String dateB = b != null && b.getDate() != null ? b.getDate() : "";
                int dateCompare = dateB.compareTo(dateA);
                if (dateCompare != 0) {
                    return dateCompare;
                }
                long idA = a != null ? a.getId() : 0L;
                long idB = b != null ? b.getId() : 0L;
                return Long.compare(idB, idA);
            }
        });
        return sorted;
    }

    public static long calculateTotalIncome(ArrayList<Transaction> list) {
        long total = 0L;
        if (list == null) {
            return total;
        }
        for (Transaction transaction : list) {
            if (transaction != null && TransactionType.INCOME.equals(transaction.getType())) {
                total += transaction.getAmount();
            }
        }
        return total;
    }

    public static long calculateTotalExpense(ArrayList<Transaction> list) {
        long total = 0L;
        if (list == null) {
            return total;
        }
        for (Transaction transaction : list) {
            if (transaction != null && TransactionType.EXPENSE.equals(transaction.getType())) {
                total += transaction.getAmount();
            }
        }
        return total;
    }

    public static long calculateTotalDebt(ArrayList<Transaction> list) {
        long total = 0L;
        if (list == null) {
            return total;
        }
        for (Transaction transaction : list) {
            if (transaction != null
                    && TransactionType.DEBT.equals(transaction.getType())
                    && !Category.isSettlementCategory(transaction.getCategory())) {
                total += transaction.getAmount();
            }
        }
        return total;
    }

    public static long calculateTotalLoan(ArrayList<Transaction> list) {
        long total = 0L;
        if (list == null) {
            return total;
        }
        for (Transaction transaction : list) {
            if (transaction != null
                    && TransactionType.LOAN.equals(transaction.getType())
                    && !Category.isSettlementCategory(transaction.getCategory())) {
                total += transaction.getAmount();
            }
        }
        return total;
    }

    public static long calculateBalance(long totalIncome, long totalExpense) {
        return totalIncome - totalExpense;
    }

    public static long calculateRemainingBudget(long budget, long totalExpense) {
        return budget - totalExpense;
    }

    /**
     * Tính phần trăm đã dùng của ngân sách, chặn trên để không tràn kiểu int khi ngân sách rất nhỏ.
     */
    public static int calculateUsagePercent(long budget, long spent) {
        if (budget <= 0L) {
            return spent > 0L ? 100 : 0;
        }
        return (int) Math.min(Integer.MAX_VALUE, Math.round((spent * 100.0) / budget));
    }

    public static Transaction findLargestExpense(ArrayList<Transaction> list) {
        if (list == null) {
            return null;
        }
        Transaction largest = null;
        for (Transaction transaction : list) {
            if (transaction != null && TransactionType.EXPENSE.equals(transaction.getType())) {
                if (largest == null || transaction.getAmount() > largest.getAmount()) {
                    largest = transaction;
                }
            }
        }
        return largest;
    }

    public static ArrayList<CategorySummary> calculateCategorySummaries(ArrayList<Transaction> list) {
        LinkedHashMap<String, Long> totalsByCategory = new LinkedHashMap<>();
        long totalExpense = 0L;
        if (list != null) {
            for (Transaction transaction : list) {
                if (transaction != null && TransactionType.EXPENSE.equals(transaction.getType())) {
                    String category = transaction.getCategory();
                    Long previous = totalsByCategory.get(category);
                    long updated = (previous == null ? 0L : previous) + transaction.getAmount();
                    totalsByCategory.put(category, updated);
                    totalExpense += transaction.getAmount();
                }
            }
        }

        LinkedHashMap<String, Integer> percentages = calculatePercentages(totalsByCategory, totalExpense);
        ArrayList<CategorySummary> summaries = new ArrayList<>();
        for (Map.Entry<String, Long> entry : totalsByCategory.entrySet()) {
            summaries.add(new CategorySummary(
                    entry.getKey(),
                    entry.getValue(),
                    percentages.get(entry.getKey())
            ));
        }

        Collections.sort(summaries, new Comparator<CategorySummary>() {
            @Override
            public int compare(CategorySummary a, CategorySummary b) {
                return Long.compare(b.getTotalAmount(), a.getTotalAmount());
            }
        });
        return summaries;
    }

    /**
     * Chia phần trăm theo phương pháp phần dư lớn nhất để tổng các danh mục luôn bằng 100%.
     */
    private static LinkedHashMap<String, Integer> calculatePercentages(
            LinkedHashMap<String, Long> amounts,
            long total
    ) {
        LinkedHashMap<String, Integer> percentages = new LinkedHashMap<>();
        final LinkedHashMap<String, Long> remainders = new LinkedHashMap<>();
        int assigned = 0;
        for (Map.Entry<String, Long> entry : amounts.entrySet()) {
            long scaled = entry.getValue() * 100L;
            int floor = total > 0L ? (int) (scaled / total) : 0;
            percentages.put(entry.getKey(), floor);
            remainders.put(entry.getKey(), total > 0L ? scaled % total : 0L);
            assigned += floor;
        }
        if (total <= 0L) {
            return percentages;
        }
        ArrayList<String> byRemainder = new ArrayList<>(amounts.keySet());
        Collections.sort(byRemainder, new Comparator<String>() {
            @Override
            public int compare(String a, String b) {
                return Long.compare(remainders.get(b), remainders.get(a));
            }
        });
        for (int i = 0; i < 100 - assigned && i < byRemainder.size(); i++) {
            String key = byRemainder.get(i);
            percentages.put(key, percentages.get(key) + 1);
        }
        return percentages;
    }

    public static DashboardSummary calculateDashboardSummary(
            ArrayList<Transaction> allTransactions,
            String currentMonthKey,
            int recentLimit
    ) {
        ArrayList<Transaction> monthTransactions = filterByMonth(allTransactions, currentMonthKey);
        long totalIncome = calculateTotalIncome(monthTransactions);
        long totalExpense = calculateTotalExpense(monthTransactions);
        long balance = calculateBalance(totalIncome, totalExpense);
        long totalDebt = calculateTotalDebt(monthTransactions);
        long totalLoan = calculateTotalLoan(monthTransactions);
        Transaction largestExpense = findLargestExpense(monthTransactions);
        ArrayList<CategorySummary> categorySummaries = calculateCategorySummaries(monthTransactions);

        ArrayList<Transaction> sortedMonth = sortNewestFirst(monthTransactions);
        ArrayList<Transaction> recent = new ArrayList<>();
        int limit = Math.max(0, recentLimit);
        for (int i = 0; i < sortedMonth.size() && i < limit; i++) {
            recent.add(sortedMonth.get(i));
        }

        return new DashboardSummary(
                totalIncome,
                totalExpense,
                balance,
                totalDebt,
                totalLoan,
                largestExpense,
                categorySummaries,
                recent
        );
    }

    public static ArrayList<DailyPoint> calculateDailySeries(
            ArrayList<Transaction> allTransactions,
            String monthKey,
            String transactionType
    ) {
        ArrayList<DailyPoint> series = new ArrayList<>();
        if (!DateUtils.isValidMonthKey(monthKey) || !TransactionType.isValidType(transactionType)) {
            return series;
        }
        int year = Integer.parseInt(monthKey.substring(0, 4));
        int month1Based = Integer.parseInt(monthKey.substring(5, 7));
        int daysInMonth = DateUtils.getDaysInMonth(monthKey);
        long[] dailyTotals = new long[daysInMonth + 1];

        ArrayList<Transaction> monthTransactions = filterByMonth(allTransactions, monthKey);
        for (Transaction transaction : monthTransactions) {
            if (transaction != null && transactionType.equals(transaction.getType())) {
                int[] parts = DateUtils.parseIsoDateParts(transaction.getDate());
                if (parts != null && parts[2] >= 1 && parts[2] <= daysInMonth) {
                    dailyTotals[parts[2]] += transaction.getAmount();
                }
            }
        }

        for (int day = 1; day <= daysInMonth; day++) {
            String isoDate = DateUtils.formatIsoDate(year, month1Based, day);
            series.add(new DailyPoint(day, isoDate, dailyTotals[day]));
        }
        return series;
    }

    public static ArrayList<CategoryBudgetStatus> calculateCategoryBudgetStatuses(
            ArrayList<Transaction> allTransactions,
            String monthKey,
            Map<String, Long> configuredCategoryBudgets
    ) {
        LinkedHashMap<String, Long> spentByCategory = new LinkedHashMap<>();
        ArrayList<Transaction> monthTransactions = filterByMonth(allTransactions, monthKey);
        for (Transaction transaction : monthTransactions) {
            if (transaction != null && TransactionType.EXPENSE.equals(transaction.getType())) {
                String code = transaction.getCategory();
                Long prev = spentByCategory.get(code);
                spentByCategory.put(code, (prev == null ? 0L : prev) + transaction.getAmount());
            }
        }

        ArrayList<CategoryBudgetStatus> statuses = new ArrayList<>();
        ArrayList<Category> expenseCategories = Category.getCategoriesForType(TransactionType.EXPENSE);
        for (Category category : expenseCategories) {
            String code = category.getCode();
            long spent = spentByCategory.containsKey(code) ? spentByCategory.get(code) : 0L;
            Long budget = configuredCategoryBudgets != null ? configuredCategoryBudgets.get(code) : null;
            statuses.add(new CategoryBudgetStatus(code, budget, spent));
        }
        return statuses;
    }

    /**
     * Tính tổng hạn mức đã phân bổ cho các danh mục chi tiêu trong tháng.
     */
    public static long calculateTotalAllocatedCategoryBudget(Map<String, Long> configuredCategoryBudgets) {
        long total = 0L;
        if (configuredCategoryBudgets == null || configuredCategoryBudgets.isEmpty()) {
            return total;
        }
        for (Long amount : configuredCategoryBudgets.values()) {
            if (amount != null && amount >= 0L) {
                total += amount;
            }
        }
        return total;
    }

    /**
     * Tính số dư hiện tại cho từng ví: initialBalance + (INCOME + DEBT) - (EXPENSE + LOAN).
     */
    public static ArrayList<WalletSummary> calculateWalletSummaries(
            ArrayList<Wallet> wallets,
            ArrayList<Transaction> allTransactions
    ) {
        ArrayList<WalletSummary> summaries = new ArrayList<>();
        if (wallets == null) {
            return summaries;
        }
        LinkedHashMap<Long, Long> deltaByWallet = new LinkedHashMap<>();
        if (allTransactions != null) {
            for (Transaction transaction : allTransactions) {
                if (transaction == null) {
                    continue;
                }
                long walletId = transaction.getWalletId();
                long signedDelta = TransactionType.isCashInflow(transaction.getType())
                        ? transaction.getAmount()
                        : -transaction.getAmount();
                Long prev = deltaByWallet.get(walletId);
                deltaByWallet.put(walletId, (prev == null ? 0L : prev) + signedDelta);
            }
        }
        for (Wallet wallet : wallets) {
            if (wallet == null) {
                continue;
            }
            Long delta = deltaByWallet.get(wallet.getId());
            long currentBalance = wallet.getInitialBalance() + (delta == null ? 0L : delta);
            summaries.add(new WalletSummary(wallet, currentBalance));
        }
        return summaries;
    }

    public static long calculateTotalWalletsBalance(ArrayList<WalletSummary> walletSummaries) {
        long total = 0L;
        if (walletSummaries == null) {
            return total;
        }
        for (WalletSummary summary : walletSummaries) {
            if (summary != null) {
                total += summary.getCurrentBalance();
            }
        }
        return total;
    }

    /**
     * Tính số dư dự kiến của ví sau khi thêm mới hoặc chỉnh sửa một giao dịch.
     */
    public static long calculateProjectedWalletBalance(
            long currentWalletBalance,
            long targetWalletId,
            String newType,
            long newAmount,
            Transaction existingTransaction
    ) {
        long baseBalance = currentWalletBalance;
        if (existingTransaction != null && existingTransaction.getWalletId() == targetWalletId) {
            long oldDelta = TransactionType.isCashInflow(existingTransaction.getType())
                    ? existingTransaction.getAmount()
                    : -existingTransaction.getAmount();
            baseBalance -= oldDelta;
        }
        long newDelta = TransactionType.isCashInflow(newType) ? newAmount : -newAmount;
        return baseBalance + newDelta;
    }

    /**
     * Lọc và sắp xếp các khoản Đi vay / Cho vay chưa tất toán (ưu tiên quá hạn/sắp đến hạn trước).
     */
    public static ArrayList<Transaction> getOpenDebtLoanReminders(ArrayList<Transaction> allTransactions) {
        ArrayList<Transaction> reminders = new ArrayList<>();
        if (allTransactions == null) {
            return reminders;
        }
        for (Transaction tx : allTransactions) {
            if (tx != null && tx.isTrackableDebtOrLoan() && !tx.isSettled()) {
                reminders.add(tx);
            }
        }
        Collections.sort(reminders, new Comparator<Transaction>() {
            @Override
            public int compare(Transaction a, Transaction b) {
                boolean hasDueA = DateUtils.parseIsoDateParts(a.getDueDate()) != null;
                boolean hasDueB = DateUtils.parseIsoDateParts(b.getDueDate()) != null;
                if (hasDueA && !hasDueB) {
                    return -1;
                }
                if (!hasDueA && hasDueB) {
                    return 1;
                }
                if (hasDueA) {
                    int dueCompare = a.getDueDate().compareTo(b.getDueDate());
                    if (dueCompare != 0) {
                        return dueCompare;
                    }
                }
                String dateA = a.getDate() != null ? a.getDate() : "";
                String dateB = b.getDate() != null ? b.getDate() : "";
                int dateCompare = dateB.compareTo(dateA);
                if (dateCompare != 0) {
                    return dateCompare;
                }
                return Long.compare(b.getId(), a.getId());
            }
        });
        return reminders;
    }

    /**
     * Tạo giao dịch tất toán đối ứng cho một khoản Đi vay (tạo Trả nợ) hoặc Cho vay (tạo Thu hồi nợ).
     */
    public static Transaction buildSettlementTransaction(
            Transaction original,
            String todayIsoDate,
            String settlementDescription
    ) {
        if (original == null || !original.isTrackableDebtOrLoan()) {
            return null;
        }
        String safeDesc = settlementDescription == null ? "" : settlementDescription.trim();
        if (safeDesc.length() > TransactionValidator.MAX_DESCRIPTION_LENGTH) {
            safeDesc = safeDesc.substring(0, TransactionValidator.MAX_DESCRIPTION_LENGTH);
        }
        if (TransactionType.DEBT.equals(original.getType())) {
            return new Transaction(
                    0L,
                    safeDesc,
                    original.getAmount(),
                    TransactionType.LOAN,
                    Category.REPAY_DEBT.getCode(),
                    todayIsoDate,
                    original.getWalletId(),
                    null,
                    true
            );
        } else {
            return new Transaction(
                    0L,
                    safeDesc,
                    original.getAmount(),
                    TransactionType.DEBT,
                    Category.COLLECT_DEBT.getCode(),
                    todayIsoDate,
                    original.getWalletId(),
                    null,
                    true
            );
        }
    }

    /**
     * Tạo giao dịch chênh lệch để khớp số dư ví thực tế. Trả về null nếu số dư đã khớp.
     */
    public static Transaction buildBalanceAdjustmentTransaction(
            long walletId,
            long currentBalance,
            long actualBalance,
            String todayIsoDate,
            String description
    ) {
        long delta = actualBalance - currentBalance;
        if (delta == 0L) {
            return null;
        }
        if (delta > 0L) {
            return new Transaction(
                    description,
                    delta,
                    TransactionType.INCOME,
                    Category.OTHER_INCOME.getCode(),
                    todayIsoDate,
                    walletId
            );
        }
        return new Transaction(
                description,
                Math.abs(delta),
                TransactionType.EXPENSE,
                Category.OTHER_EXPENSE.getCode(),
                todayIsoDate,
                walletId
        );
    }

    /**
     * Tìm kiếm giao dịch không phân biệt dấu tiếng Việt theo nội dung, danh mục, ví, ngày và số tiền.
     */
    public static ArrayList<Transaction> searchTransactions(
            ArrayList<Transaction> allTransactions,
            String rawQuery,
            Map<String, String> categoryLabels,
            Map<Long, String> walletNames
    ) {
        String normalizedQuery = normalizeForSearch(rawQuery);
        if (normalizedQuery.isEmpty() || allTransactions == null) {
            return new ArrayList<>();
        }
        String digitsQuery = normalizedQuery.replaceAll("[^0-9]", "");
        ArrayList<Transaction> matches = new ArrayList<>();
        for (Transaction transaction : allTransactions) {
            if (transaction == null) {
                continue;
            }
            String descNorm = normalizeForSearch(transaction.getDescription());
            String categoryLabel = categoryLabels != null ? categoryLabels.get(transaction.getCategory()) : "";
            String catNorm = normalizeForSearch(categoryLabel);
            String walletName = walletNames != null ? walletNames.get(transaction.getWalletId()) : "";
            String walletNorm = normalizeForSearch(walletName);
            String displayDate = DateUtils.formatDisplayDate(transaction.getDate());
            String amountStr = String.valueOf(transaction.getAmount());

            boolean matched = descNorm.contains(normalizedQuery)
                    || catNorm.contains(normalizedQuery)
                    || walletNorm.contains(normalizedQuery)
                    || displayDate.contains(normalizedQuery)
                    || (transaction.getDate() != null && transaction.getDate().contains(normalizedQuery))
                    || amountStr.contains(normalizedQuery)
                    || (!digitsQuery.isEmpty()
                    && normalizedQuery.matches("[0-9.,\\s]+")
                    && amountStr.contains(digitsQuery));

            if (matched) {
                matches.add(transaction);
            }
        }
        return sortNewestFirst(matches);
    }

    private static String normalizeForSearch(String input) {
        if (input == null) {
            return "";
        }
        String trimmed = input.trim().toLowerCase(Locale.ROOT);
        if (trimmed.isEmpty()) {
            return "";
        }
        String replaced = trimmed.replace('\u0111', 'd').replace('\u0110', 'd');
        String decomposed = Normalizer.normalize(replaced, Normalizer.Form.NFD);
        return DIACRITICS_PATTERN.matcher(decomposed).replaceAll("");
    }
}
