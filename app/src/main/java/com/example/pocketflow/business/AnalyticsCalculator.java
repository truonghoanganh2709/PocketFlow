package com.example.pocketflow.business;

import com.example.pocketflow.model.Transaction;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Pure calendar and transaction calculations used by analytics screens. */
public final class AnalyticsCalculator {
    public enum Granularity { DAILY, WEEKLY, MONTHLY }

    private AnalyticsCalculator() {}

    public static ArrayList<Transaction> filterByDateRangeAndType(
            List<Transaction> transactions, LocalDate start, LocalDate end, String type) {
        ArrayList<Transaction> result = new ArrayList<>();
        if (transactions == null || start == null || end == null || end.isBefore(start)) {
            return result;
        }
        for (Transaction transaction : transactions) {
            if (transaction == null) continue;
            LocalDate date;
            try {
                date = LocalDate.parse(transaction.getDate());
            } catch (RuntimeException invalidDate) {
                continue;
            }
            boolean dateMatches = !date.isBefore(start) && !date.isAfter(end);
            boolean typeMatches = type == null || "ALL".equals(type)
                    || type.equals(transaction.getType());
            if (dateMatches && typeMatches) result.add(transaction);
        }
        return result;
    }

    public static AnalyticsSummary summarize(List<Transaction> transactions) {
        long income = 0;
        long expense = 0;
        Map<String, Long> categoryTotals = new TreeMap<>();
        int count = 0;
        if (transactions != null) {
            for (Transaction transaction : transactions) {
                if (transaction == null) continue;
                count++;
                if ("INCOME".equals(transaction.getType())) {
                    income += transaction.getAmount();
                } else if ("EXPENSE".equals(transaction.getType())) {
                    expense += transaction.getAmount();
                    categoryTotals.put(transaction.getCategory(),
                            categoryTotals.getOrDefault(transaction.getCategory(), 0L)
                                    + transaction.getAmount());
                }
            }
        }
        return new AnalyticsSummary(income, expense, count, categoryTotals);
    }

    public static PeriodComparison compareTotals(long current, long previous) {
        long difference = current - previous;
        Double percent = previous == 0 ? null : difference * 100.0 / previous;
        return new PeriodComparison(current, previous, difference, percent);
    }

    public static ArrayList<ChartBucket> buildSeries(List<Transaction> transactions,
            LocalDate start, LocalDate end, Granularity granularity) {
        ArrayList<ChartBucket> result = new ArrayList<>();
        if (start == null || end == null || end.isBefore(start) || granularity == null) {
            return result;
        }
        LocalDate bucketStart = firstBucket(start, granularity);
        LocalDate lastBucket = firstBucket(end, granularity);
        LinkedHashMap<LocalDate, ChartBucket> buckets = new LinkedHashMap<>();
        for (LocalDate current = bucketStart; !current.isAfter(lastBucket);
                current = nextBucket(current, granularity)) {
            buckets.put(current, new ChartBucket(current));
        }
        if (transactions != null) {
            for (Transaction transaction : transactions) {
                if (transaction == null) continue;
                LocalDate date;
                try {
                    date = LocalDate.parse(transaction.getDate());
                } catch (RuntimeException invalidDate) {
                    continue;
                }
                if (date.isBefore(start) || date.isAfter(end)) continue;
                ChartBucket bucket = buckets.get(firstBucket(date, granularity));
                if (bucket != null) bucket.add(transaction);
            }
        }
        result.addAll(buckets.values());
        return result;
    }

    private static LocalDate firstBucket(LocalDate date, Granularity granularity) {
        switch (granularity) {
            case WEEKLY:
                return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case MONTHLY:
                return date.withDayOfMonth(1);
            case DAILY:
            default:
                return date;
        }
    }

    private static LocalDate nextBucket(LocalDate date, Granularity granularity) {
        switch (granularity) {
            case WEEKLY: return date.plusWeeks(1);
            case MONTHLY: return date.plusMonths(1);
            case DAILY:
            default: return date.plusDays(1);
        }
    }

    public static final class AnalyticsSummary {
        private final long incomeTotal;
        private final long expenseTotal;
        private final int transactionCount;
        private final Map<String, Long> expenseByCategory;

        AnalyticsSummary(long incomeTotal, long expenseTotal, int transactionCount,
                Map<String, Long> expenseByCategory) {
            this.incomeTotal = incomeTotal;
            this.expenseTotal = expenseTotal;
            this.transactionCount = transactionCount;
            this.expenseByCategory = new TreeMap<>(expenseByCategory);
        }

        public long getIncomeTotal() { return incomeTotal; }
        public long getExpenseTotal() { return expenseTotal; }
        public long getNetTotal() { return incomeTotal - expenseTotal; }
        public int getTransactionCount() { return transactionCount; }
        public boolean hasTransactions() { return transactionCount > 0; }
        public Map<String, Long> getExpenseByCategory() { return new TreeMap<>(expenseByCategory); }
    }

    public static final class ChartBucket {
        private final LocalDate startDate;
        private long incomeTotal;
        private long expenseTotal;
        private int transactionCount;

        ChartBucket(LocalDate startDate) { this.startDate = startDate; }

        void add(Transaction transaction) {
            transactionCount++;
            if ("INCOME".equals(transaction.getType())) incomeTotal += transaction.getAmount();
            if ("EXPENSE".equals(transaction.getType())) expenseTotal += transaction.getAmount();
        }

        public LocalDate getStartDate() { return startDate; }
        public long getIncomeTotal() { return incomeTotal; }
        public long getExpenseTotal() { return expenseTotal; }
        public int getTransactionCount() { return transactionCount; }
        public boolean isEmpty() { return transactionCount == 0; }
    }

    public static final class PeriodComparison {
        private final long currentTotal;
        private final long previousTotal;
        private final long difference;
        private final Double percentChange;

        PeriodComparison(long currentTotal, long previousTotal, long difference, Double percentChange) {
            this.currentTotal = currentTotal;
            this.previousTotal = previousTotal;
            this.difference = difference;
            this.percentChange = percentChange;
        }

        public long getCurrentTotal() { return currentTotal; }
        public long getPreviousTotal() { return previousTotal; }
        public long getDifference() { return difference; }
        public Double getPercentChange() { return percentChange; }
        public boolean hasPercentChange() { return percentChange != null; }
    }
}
