package com.example.pocketflow.business;

import com.example.pocketflow.model.AnalyticsFilter;
import com.example.pocketflow.model.AnalyticsResult;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.repository.TransactionRepository;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Coordinates transaction queries and pure analytics calculations. */
public final class AnalyticsService {
    private final TransactionRepository transactions;

    public AnalyticsService(TransactionRepository transactions) {
        this.transactions = transactions;
    }

    public AnalyticsResult calculate(AnalyticsFilter filter) {
        if (filter == null || filter.getStartDate() == null || filter.getEndDate() == null
                || filter.getEndDate().isBefore(filter.getStartDate())) {
            AnalyticsCalculator.AnalyticsSummary empty = AnalyticsCalculator.summarize(new ArrayList<>());
            return new AnalyticsResult(0, 0, 0, new ArrayList<>(), new ArrayList<>(),
                    new AnalyticsResult.PeriodTotals(0, 0, 0, 0, null, null));
        }

        ArrayList<Transaction> currentTransactions = transactions.getByDateRangeAndType(
                filter.getStartDate(), filter.getEndDate(), filter.getTransactionType());
        AnalyticsCalculator.AnalyticsSummary current = AnalyticsCalculator.summarize(currentTransactions);

        long dayCount = ChronoUnit.DAYS.between(filter.getStartDate(), filter.getEndDate()) + 1;
        LocalDate previousEnd = filter.getStartDate().minusDays(1);
        LocalDate previousStart = previousEnd.minusDays(dayCount - 1);
        AnalyticsCalculator.AnalyticsSummary previous = AnalyticsCalculator.summarize(
                transactions.getByDateRangeAndType(previousStart, previousEnd,
                        filter.getTransactionType()));

        AnalyticsCalculator.PeriodComparison incomeChange = AnalyticsCalculator.compareTotals(
                current.getIncomeTotal(), previous.getIncomeTotal());
        AnalyticsCalculator.PeriodComparison expenseChange = AnalyticsCalculator.compareTotals(
                current.getExpenseTotal(), previous.getExpenseTotal());

        ArrayList<AnalyticsResult.CategoryTotal> categories = new ArrayList<>();
        for (Map.Entry<String, Long> entry : current.getExpenseByCategory().entrySet()) {
            categories.add(new AnalyticsResult.CategoryTotal(entry.getKey(), entry.getValue()));
        }
        categories.sort(Comparator.comparingLong(AnalyticsResult.CategoryTotal::getAmount)
                .reversed().thenComparing(AnalyticsResult.CategoryTotal::getCategory));

        ArrayList<AnalyticsResult.ChartPoint> points = new ArrayList<>();
        AnalyticsCalculator.Granularity granularity = granularity(filter.getGranularity());
        for (AnalyticsCalculator.ChartBucket bucket : AnalyticsCalculator.buildSeries(
                currentTransactions, filter.getStartDate(), filter.getEndDate(), granularity)) {
            points.add(new AnalyticsResult.ChartPoint(bucket.getStartDate(),
                    bucket.getIncomeTotal(), bucket.getExpenseTotal(), bucket.getTransactionCount()));
        }

        AnalyticsResult.PeriodTotals comparison = new AnalyticsResult.PeriodTotals(
                previous.getIncomeTotal(), previous.getExpenseTotal(), incomeChange.getDifference(),
                expenseChange.getDifference(), incomeChange.getPercentChange(),
                expenseChange.getPercentChange());
        return new AnalyticsResult(current.getIncomeTotal(), current.getExpenseTotal(),
                current.getTransactionCount(), categories, points, comparison);
    }

    private AnalyticsCalculator.Granularity granularity(String value) {
        if (AnalyticsFilter.WEEKLY.equals(value)) return AnalyticsCalculator.Granularity.WEEKLY;
        if (AnalyticsFilter.MONTHLY.equals(value)) return AnalyticsCalculator.Granularity.MONTHLY;
        return AnalyticsCalculator.Granularity.DAILY;
    }
}
