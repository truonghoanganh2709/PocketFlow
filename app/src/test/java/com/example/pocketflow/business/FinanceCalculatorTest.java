package com.example.pocketflow.business;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.pocketflow.database.SampleDataHelper;
import com.example.pocketflow.model.Category;
import com.example.pocketflow.model.CategoryBudgetStatus;
import com.example.pocketflow.model.CategorySummary;
import com.example.pocketflow.model.DailyPoint;
import com.example.pocketflow.model.DashboardSummary;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.model.TransactionType;
import com.example.pocketflow.model.Wallet;
import com.example.pocketflow.model.WalletSummary;
import com.example.pocketflow.model.WalletType;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class FinanceCalculatorTest {

    @Test
    public void handCalculatedExampleFromNghiepVu_matchesExactly() {
        ArrayList<Transaction> list = new ArrayList<>();
        list.add(new Transaction(1, "Lương part-time", 3_000_000L, TransactionType.INCOME, Category.SALARY.getCode(), "2026-12-01"));
        list.add(new Transaction(2, "Ăn trưa", 35_000L, TransactionType.EXPENSE, Category.FOOD.getCode(), "2026-12-02"));
        list.add(new Transaction(3, "Đổ xăng", 70_000L, TransactionType.EXPENSE, Category.TRANSPORT.getCode(), "2026-12-03"));
        list.add(new Transaction(4, "Mua giáo trình", 150_000L, TransactionType.EXPENSE, Category.EDUCATION.getCode(), "2026-12-04"));
        list.add(new Transaction(5, "Ăn tối", 45_000L, TransactionType.EXPENSE, Category.FOOD.getCode(), "2026-12-05"));
        // Out-of-month record should be excluded from December dashboard
        list.add(new Transaction(6, "Chi tháng trước", 999_000L, TransactionType.EXPENSE, Category.BILLS.getCode(), "2026-11-30"));

        DashboardSummary summary = FinanceCalculator.calculateDashboardSummary(list, "2026-12", 5);

        assertEquals(3_000_000L, summary.getTotalIncome());
        assertEquals(300_000L, summary.getTotalExpense());
        assertEquals(2_700_000L, summary.getBalance());
        assertEquals(1_700_000L, FinanceCalculator.calculateRemainingBudget(2_000_000L, summary.getTotalExpense()));
        assertEquals(-50_000L, FinanceCalculator.calculateRemainingBudget(100_000L, 150_000L));

        assertNotNull(summary.getLargestExpense());
        assertEquals("Mua giáo trình", summary.getLargestExpense().getDescription());
        assertEquals(150_000L, summary.getLargestExpense().getAmount());

        ArrayList<CategorySummary> cats = summary.getCategorySummaries();
        assertEquals(3, cats.size());
        // Sorted descending by amount: Education (150k), Food (80k), Transport (70k)
        assertEquals(Category.EDUCATION.getCode(), cats.get(0).getCategoryCode());
        assertEquals(150_000L, cats.get(0).getTotalAmount());
        assertEquals(50, cats.get(0).getPercentage());
        assertEquals(Category.FOOD.getCode(), cats.get(1).getCategoryCode());
        assertEquals(80_000L, cats.get(1).getTotalAmount());
        assertEquals(Category.TRANSPORT.getCode(), cats.get(2).getCategoryCode());
        assertEquals(70_000L, cats.get(2).getTotalAmount());

        // Recent list newest first, limited to 5
        assertEquals(5, summary.getRecentTransactions().size());
        assertEquals("2026-12-05", summary.getRecentTransactions().get(0).getDate());
        assertEquals("2026-12-01", summary.getRecentTransactions().get(4).getDate());
    }

    @Test
    public void categoryPercentages_alwaysAddUpTo100() {
        // Ba danh mục bằng nhau: làm tròn riêng từng mục chỉ cho tổng 99%
        ArrayList<Transaction> equalParts = new ArrayList<>();
        equalParts.add(new Transaction(1, "A", 100_000L, TransactionType.EXPENSE, Category.FOOD.getCode(), "2026-12-01"));
        equalParts.add(new Transaction(2, "B", 100_000L, TransactionType.EXPENSE, Category.BILLS.getCode(), "2026-12-01"));
        equalParts.add(new Transaction(3, "C", 100_000L, TransactionType.EXPENSE, Category.HEALTH.getCode(), "2026-12-01"));
        assertEquals(100, sumPercentages(equalParts));

        ArrayList<Transaction> samples = SampleDataHelper.buildSampleTransactions("2026-12-22");
        assertEquals(100, sumPercentages(FinanceCalculator.filterByMonth(samples, "2026-12")));
        assertEquals(100, sumPercentages(FinanceCalculator.filterByMonth(samples, "2026-11")));
        assertEquals(0, sumPercentages(new ArrayList<>()));
    }

    private int sumPercentages(ArrayList<Transaction> list) {
        int sum = 0;
        for (CategorySummary summary : FinanceCalculator.calculateCategorySummaries(list)) {
            sum += summary.getPercentage();
        }
        return sum;
    }

    @Test
    public void usagePercent_doesNotOverflowWhenBudgetIsTiny() {
        assertEquals(77, FinanceCalculator.calculateUsagePercent(3_000_000L, 2_310_000L));
        assertEquals(150, FinanceCalculator.calculateUsagePercent(100_000L, 150_000L));
        assertEquals(0, FinanceCalculator.calculateUsagePercent(0L, 0L));
        assertEquals(100, FinanceCalculator.calculateUsagePercent(0L, 1L));
        assertEquals(Integer.MAX_VALUE, FinanceCalculator.calculateUsagePercent(1L, 999_999_999_999L));
        assertEquals(Integer.MAX_VALUE,
                new CategoryBudgetStatus(Category.FOOD.getCode(), 1L, 999_999_999_999L).getUsagePercent());
    }

    @Test
    public void sampleDatasetOf24Transactions_respectsMonthBoundaries() {
        ArrayList<Transaction> samples = SampleDataHelper.buildSampleTransactions("2026-12-22");
        assertEquals(24, samples.size());

        ArrayList<Transaction> dec = FinanceCalculator.filterByMonth(samples, "2026-12");
        ArrayList<Transaction> nov = FinanceCalculator.filterByMonth(samples, "2026-11");
        assertEquals(18, dec.size());
        assertEquals(6, nov.size());

        DashboardSummary summary = FinanceCalculator.calculateDashboardSummary(samples, "2026-12", 5);
        long expectedIncome = 3_500_000L + 500_000L + 120_000L + 1_000_000L;
        long expectedExpense = 1_200_000L + 20_000L + 70_000L + 150_000L + 35_000L
                + 260_000L + 95_000L + 220_000L + 85_000L + 35_000L + 60_000L + 80_000L;

        assertEquals(expectedIncome, summary.getTotalIncome());
        assertEquals(expectedExpense, summary.getTotalExpense());
        assertEquals(expectedIncome - expectedExpense, summary.getBalance());
        assertEquals(200_000L, summary.getTotalDebt());
        assertEquals(100_000L, summary.getTotalLoan());
        assertEquals("Tiền trọ đầu tháng", summary.getLargestExpense().getDescription());
        assertEquals(5, summary.getRecentTransactions().size());
    }

    @Test
    public void emptyListAndIncomeOnly_returnCleanZeroStates() {
        DashboardSummary empty = FinanceCalculator.calculateDashboardSummary(new ArrayList<>(), "2026-12", 5);
        assertEquals(0L, empty.getTotalIncome());
        assertEquals(0L, empty.getTotalExpense());
        assertEquals(0L, empty.getBalance());
        assertNull(empty.getLargestExpense());
        assertTrue(empty.getCategorySummaries().isEmpty());
        assertTrue(empty.getRecentTransactions().isEmpty());

        ArrayList<Transaction> incomeOnly = new ArrayList<>();
        incomeOnly.add(new Transaction(1, "Lương", 5_000_000L, TransactionType.INCOME, Category.SALARY.getCode(), "2026-12-10"));
        DashboardSummary summary = FinanceCalculator.calculateDashboardSummary(incomeOnly, "2026-12", 5);
        assertEquals(5_000_000L, summary.getTotalIncome());
        assertEquals(0L, summary.getTotalExpense());
        assertNull(summary.getLargestExpense());
        assertTrue(summary.getCategorySummaries().isEmpty());
    }

    @Test
    public void tiedLargestExpenseAndTypeFiltersAndSorting_workCorrectly() {
        ArrayList<Transaction> list = new ArrayList<>();
        list.add(new Transaction(1, "Chi 1", 100_000L, TransactionType.EXPENSE, Category.FOOD.getCode(), "2026-12-01"));
        list.add(new Transaction(2, "Chi 2", 100_000L, TransactionType.EXPENSE, Category.SHOPPING.getCode(), "2026-12-31"));
        list.add(new Transaction(3, "Thu 1", 200_000L, TransactionType.INCOME, Category.BONUS.getCode(), "2026-12-31"));

        Transaction largest = FinanceCalculator.findLargestExpense(list);
        assertNotNull(largest);
        assertEquals(100_000L, largest.getAmount());

        assertEquals(3, FinanceCalculator.filterByType(list, TransactionType.FILTER_ALL).size());
        assertEquals(1, FinanceCalculator.filterByType(list, TransactionType.INCOME).size());
        assertEquals(2, FinanceCalculator.filterByType(list, TransactionType.EXPENSE).size());

        ArrayList<Transaction> sorted = FinanceCalculator.sortNewestFirst(list);
        assertEquals(3L, sorted.get(0).getId());
        assertEquals(2L, sorted.get(1).getId());
        assertEquals(1L, sorted.get(2).getId());
    }

    @Test
    public void calculateDailySeries_aggregatesSeparatelyForIncomeAndExpense() {
        ArrayList<Transaction> list = new ArrayList<>();
        list.add(new Transaction(1, "Lương 1", 2_000_000L, TransactionType.INCOME, Category.SALARY.getCode(), "2026-12-05"));
        list.add(new Transaction(2, "Thưởng", 500_000L, TransactionType.INCOME, Category.BONUS.getCode(), "2026-12-05"));
        list.add(new Transaction(3, "Ăn sáng", 25_000L, TransactionType.EXPENSE, Category.FOOD.getCode(), "2026-12-05"));
        list.add(new Transaction(4, "Ăn trưa", 45_000L, TransactionType.EXPENSE, Category.FOOD.getCode(), "2026-12-05"));
        list.add(new Transaction(5, "Xăng", 70_000L, TransactionType.EXPENSE, Category.TRANSPORT.getCode(), "2026-12-10"));
        list.add(new Transaction(6, "Khác tháng", 999_000L, TransactionType.INCOME, Category.SALARY.getCode(), "2026-11-05"));

        ArrayList<DailyPoint> incomeSeries = FinanceCalculator.calculateDailySeries(list, "2026-12", TransactionType.INCOME);
        assertEquals(31, incomeSeries.size());
        assertEquals(2_500_000L, incomeSeries.get(4).getTotalAmount()); // day 5
        assertEquals("2026-12-05", incomeSeries.get(4).getIsoDate());
        assertEquals(0L, incomeSeries.get(9).getTotalAmount()); // day 10

        ArrayList<DailyPoint> expenseSeries = FinanceCalculator.calculateDailySeries(list, "2026-12", TransactionType.EXPENSE);
        assertEquals(31, expenseSeries.size());
        assertEquals(70_000L, expenseSeries.get(4).getTotalAmount()); // day 5
        assertEquals(70_000L, expenseSeries.get(9).getTotalAmount()); // day 10
        assertEquals(0L, expenseSeries.get(0).getTotalAmount()); // day 1

        ArrayList<DailyPoint> emptySeries = FinanceCalculator.calculateDailySeries(new ArrayList<>(), "2026-02", TransactionType.EXPENSE);
        assertEquals(28, emptySeries.size());
        for (DailyPoint point : emptySeries) {
            assertEquals(0L, point.getTotalAmount());
        }
    }

    @Test
    public void calculateCategoryBudgetStatuses_coversUnsetUnderZeroAndOverBudget() {
        ArrayList<Transaction> list = new ArrayList<>();
        list.add(new Transaction(1, "Ăn trưa", 150_000L, TransactionType.EXPENSE, Category.FOOD.getCode(), "2026-12-05"));
        list.add(new Transaction(2, "Xăng", 250_000L, TransactionType.EXPENSE, Category.TRANSPORT.getCode(), "2026-12-06"));
        list.add(new Transaction(3, "Lương", 5_000_000L, TransactionType.INCOME, Category.SALARY.getCode(), "2026-12-01"));
        list.add(new Transaction(4, "Ăn tháng trước", 900_000L, TransactionType.EXPENSE, Category.FOOD.getCode(), "2026-11-30"));

        Map<String, Long> budgets = new HashMap<>();
        budgets.put(Category.FOOD.getCode(), 500_000L);
        budgets.put(Category.TRANSPORT.getCode(), 200_000L);
        budgets.put(Category.SHOPPING.getCode(), 0L);

        ArrayList<CategoryBudgetStatus> statuses =
                FinanceCalculator.calculateCategoryBudgetStatuses(list, "2026-12", budgets);
        assertEquals(8, statuses.size());

        CategoryBudgetStatus food = findStatus(statuses, Category.FOOD.getCode());
        assertEquals(150_000L, food.getSpentAmount());
        assertEquals(350_000L, food.getRemainingAmount().longValue());
        assertEquals(30, food.getUsagePercent());
        assertTrue(food.isBudgetSet());
        assertEquals(false, food.isOverBudget());

        CategoryBudgetStatus transport = findStatus(statuses, Category.TRANSPORT.getCode());
        assertEquals(250_000L, transport.getSpentAmount());
        assertEquals(-50_000L, transport.getRemainingAmount().longValue());
        assertTrue(transport.isOverBudget());

        CategoryBudgetStatus shopping = findStatus(statuses, Category.SHOPPING.getCode());
        assertTrue(shopping.isBudgetSet());
        assertEquals(0L, shopping.getBudgetAmount().longValue());
        assertEquals(0L, shopping.getRemainingAmount().longValue());
        assertEquals(0, shopping.getUsagePercent());

        CategoryBudgetStatus bills = findStatus(statuses, Category.BILLS.getCode());
        assertEquals(false, bills.isBudgetSet());
        assertNull(bills.getBudgetAmount());
        assertNull(bills.getRemainingAmount());
    }

    private CategoryBudgetStatus findStatus(ArrayList<CategoryBudgetStatus> statuses, String code) {
        for (CategoryBudgetStatus status : statuses) {
            if (code.equals(status.getCategoryCode())) {
                return status;
            }
        }
        throw new AssertionError("Missing category status: " + code);
    }

    @Test
    public void walletBalances_includeIncomeDebtExpenseAndLoanCorrectly() {
        ArrayList<Wallet> wallets = new ArrayList<>();
        wallets.add(new Wallet(1L, "Tiền mặt", WalletType.CASH.getCode(), 500_000L));
        wallets.add(new Wallet(2L, "Ngân hàng", WalletType.BANK.getCode(), 2_000_000L));
        wallets.add(new Wallet(3L, "Tiết kiệm", WalletType.SAVINGS.getCode(), 5_000_000L));

        ArrayList<Transaction> txs = new ArrayList<>();
        txs.add(new Transaction(1L, "Lương", 3_000_000L, TransactionType.INCOME, Category.SALARY.getCode(), "2026-12-01", 2L));
        txs.add(new Transaction(2L, "Ăn trưa", 50_000L, TransactionType.EXPENSE, Category.FOOD.getCode(), "2026-12-02", 1L));
        txs.add(new Transaction(3L, "Vay bạn", 200_000L, TransactionType.DEBT, Category.BORROW_PERSONAL.getCode(), "2026-12-03", 1L));
        txs.add(new Transaction(4L, "Cho vay", 100_000L, TransactionType.LOAN, Category.LEND_PERSONAL.getCode(), "2026-12-04", 1L));

        ArrayList<WalletSummary> summaries = FinanceCalculator.calculateWalletSummaries(wallets, txs);
        assertEquals(3, summaries.size());
        assertEquals(550_000L, summaries.get(0).getCurrentBalance());   // 500k - 50k + 200k - 100k
        assertEquals(5_000_000L, summaries.get(1).getCurrentBalance()); // 2M + 3M
        assertEquals(5_000_000L, summaries.get(2).getCurrentBalance()); // 5M unchanged
        assertEquals(10_550_000L, FinanceCalculator.calculateTotalWalletsBalance(summaries));
    }

    @Test
    public void searchTransactions_supportsVietnameseAccentInsensitiveMatching() {
        ArrayList<Transaction> txs = new ArrayList<>();
        txs.add(new Transaction(1L, "Ăn trưa căn tin", 35_000L, TransactionType.EXPENSE, Category.FOOD.getCode(), "2026-12-05", 1L));
        txs.add(new Transaction(2L, "Đổ xăng", 70_000L, TransactionType.EXPENSE, Category.TRANSPORT.getCode(), "2026-12-10", 2L));
        txs.add(new Transaction(3L, "Vay bạn mua sách", 200_000L, TransactionType.DEBT, Category.BORROW_PERSONAL.getCode(), "2026-12-12", 1L));

        Map<String, String> catLabels = new HashMap<>();
        catLabels.put(Category.FOOD.getCode(), "Ăn uống");
        catLabels.put(Category.TRANSPORT.getCode(), "Di chuyển");
        catLabels.put(Category.BORROW_PERSONAL.getCode(), "Vay người thân / bạn bè");

        Map<Long, String> walletNames = new HashMap<>();
        walletNames.put(1L, "Tiền mặt");
        walletNames.put(2L, "Vietcombank");

        // Description without diacritics
        assertEquals(1, FinanceCalculator.searchTransactions(txs, "an trua", catLabels, walletNames).size());
        // Special Vietnamese letter đ -> d
        assertEquals(1, FinanceCalculator.searchTransactions(txs, "do xang", catLabels, walletNames).size());
        // Wallet name match
        assertEquals(2, FinanceCalculator.searchTransactions(txs, "tien mat", catLabels, walletNames).size());
        // Date match
        assertEquals(1, FinanceCalculator.searchTransactions(txs, "12/12/2026", catLabels, walletNames).size());
        // Amount match
        assertEquals(1, FinanceCalculator.searchTransactions(txs, "200000", catLabels, walletNames).size());
        // Empty query returns empty list
        assertTrue(FinanceCalculator.searchTransactions(txs, "   ", catLabels, walletNames).isEmpty());
    }

    @Test
    public void calculateProjectedWalletBalance_handlesCreateAndEditScenarios() {
        // New expense exceeding balance
        assertEquals(-50_000L, FinanceCalculator.calculateProjectedWalletBalance(
                100_000L, 1L, TransactionType.EXPENSE, 150_000L, null));
        // New expense matching balance exactly
        assertEquals(0L, FinanceCalculator.calculateProjectedWalletBalance(
                100_000L, 1L, TransactionType.EXPENSE, 100_000L, null));
        // New loan exceeding balance
        assertEquals(-20_000L, FinanceCalculator.calculateProjectedWalletBalance(
                100_000L, 1L, TransactionType.LOAN, 120_000L, null));
        // New income on negative wallet
        assertEquals(-50_000L, FinanceCalculator.calculateProjectedWalletBalance(
                -100_000L, 1L, TransactionType.INCOME, 50_000L, null));

        // Edit existing expense on same wallet (revert old 150k, apply new 120k -> 100k + 150k - 120k = 130k)
        Transaction existingBigExpense = new Transaction(
                1L, "Hóa đơn cũ", 150_000L, TransactionType.EXPENSE, Category.BILLS.getCode(), "2026-12-20", 1L);
        assertEquals(130_000L, FinanceCalculator.calculateProjectedWalletBalance(
                100_000L, 1L, TransactionType.EXPENSE, 120_000L, existingBigExpense));

        // Edit existing expense on same wallet (revert old 50k, apply new 200k -> 100k + 50k - 200k = -50k)
        Transaction existingSmallExpense = new Transaction(
                2L, "Ăn trưa", 50_000L, TransactionType.EXPENSE, Category.FOOD.getCode(), "2026-12-20", 1L);
        assertEquals(-50_000L, FinanceCalculator.calculateProjectedWalletBalance(
                100_000L, 1L, TransactionType.EXPENSE, 200_000L, existingSmallExpense));

        // Edit existing expense switching to another wallet (walletId 1 -> 2, no revert on wallet 2)
        assertEquals(-70_000L, FinanceCalculator.calculateProjectedWalletBalance(
                80_000L, 2L, TransactionType.EXPENSE, 150_000L, existingSmallExpense));

        // Edit existing income changed to expense on same wallet (250k - 200k - 100k = -50k)
        Transaction existingIncome = new Transaction(
                3L, "Thưởng", 200_000L, TransactionType.INCOME, Category.BONUS.getCode(), "2026-12-20", 1L);
        assertEquals(-50_000L, FinanceCalculator.calculateProjectedWalletBalance(
                250_000L, 1L, TransactionType.EXPENSE, 100_000L, existingIncome));
    }

    @Test
    public void calculateTotalAllocatedCategoryBudget_sumsConfiguredCategoriesSafely() {
        assertEquals(0L, FinanceCalculator.calculateTotalAllocatedCategoryBudget(null));
        assertEquals(0L, FinanceCalculator.calculateTotalAllocatedCategoryBudget(new HashMap<>()));

        Map<String, Long> budgets = new HashMap<>();
        budgets.put(Category.FOOD.getCode(), 3_000_000L);
        budgets.put(Category.TRANSPORT.getCode(), 1_500_000L);
        budgets.put(Category.SHOPPING.getCode(), 0L);
        budgets.put(Category.BILLS.getCode(), null);

        assertEquals(4_500_000L, FinanceCalculator.calculateTotalAllocatedCategoryBudget(budgets));
    }

    @Test
    public void debtLoanRemindersSettlementAndAdjustment_workCorrectly() {
        Transaction overdueLoan = new Transaction(1L, "Cho vay A", 100_000L, TransactionType.LOAN,
                Category.LEND_PERSONAL.getCode(), "2026-12-10", 1L, "2026-12-20", false);
        Transaction upcomingDebt = new Transaction(2L, "Vay B", 200_000L, TransactionType.DEBT,
                Category.BORROW_PERSONAL.getCode(), "2026-12-15", 2L, "2026-12-26", false);
        Transaction noDueDebt = new Transaction(3L, "Vay C", 50_000L, TransactionType.DEBT,
                Category.BORROW_PERSONAL.getCode(), "2026-12-18", 1L, null, false);
        Transaction settledDebt = new Transaction(4L, "Vay D", 80_000L, TransactionType.DEBT,
                Category.BORROW_PERSONAL.getCode(), "2026-12-01", 1L, "2026-12-05", true);
        Transaction repayTx = new Transaction(5L, "Trả nợ D", 80_000L, TransactionType.LOAN,
                Category.REPAY_DEBT.getCode(), "2026-12-05", 1L, null, false);

        ArrayList<Transaction> all = new ArrayList<>();
        all.add(noDueDebt);
        all.add(settledDebt);
        all.add(repayTx);
        all.add(upcomingDebt);
        all.add(overdueLoan);

        ArrayList<Transaction> open = FinanceCalculator.getOpenDebtLoanReminders(all);
        assertEquals(3, open.size());
        assertEquals(1L, open.get(0).getId()); // earliest dueDate 2026-12-20
        assertEquals(2L, open.get(1).getId()); // dueDate 2026-12-26
        assertEquals(3L, open.get(2).getId()); // no dueDate last

        Transaction repaySettlement = FinanceCalculator.buildSettlementTransaction(
                upcomingDebt, "2026-12-24", "Trả nợ: Vay B");
        assertNotNull(repaySettlement);
        assertEquals(TransactionType.LOAN, repaySettlement.getType());
        assertEquals(Category.REPAY_DEBT.getCode(), repaySettlement.getCategory());
        assertEquals(200_000L, repaySettlement.getAmount());
        assertEquals(2L, repaySettlement.getWalletId());
        assertTrue(repaySettlement.isSettled());

        Transaction collectSettlement = FinanceCalculator.buildSettlementTransaction(
                overdueLoan, "2026-12-24", "Thu nợ: Cho vay A");
        assertNotNull(collectSettlement);
        assertEquals(TransactionType.DEBT, collectSettlement.getType());
        assertEquals(Category.COLLECT_DEBT.getCode(), collectSettlement.getCategory());
        assertEquals(100_000L, collectSettlement.getAmount());
        assertTrue(collectSettlement.isSettled());
        assertNull(FinanceCalculator.buildSettlementTransaction(repayTx, "2026-12-24", "Ignored"));

        // Balance adjustment helper
        assertNull(FinanceCalculator.buildBalanceAdjustmentTransaction(1L, 100_000L, 100_000L, "2026-12-24", "Adj"));
        Transaction deficit = FinanceCalculator.buildBalanceAdjustmentTransaction(
                1L, 200_000L, 115_000L, "2026-12-24", "Điều chỉnh số dư");
        assertNotNull(deficit);
        assertEquals(TransactionType.EXPENSE, deficit.getType());
        assertEquals(Category.OTHER_EXPENSE.getCode(), deficit.getCategory());
        assertEquals(85_000L, deficit.getAmount());

        Transaction surplus = FinanceCalculator.buildBalanceAdjustmentTransaction(
                2L, 100_000L, 150_000L, "2026-12-24", "Điều chỉnh số dư");
        assertNotNull(surplus);
        assertEquals(TransactionType.INCOME, surplus.getType());
        assertEquals(Category.OTHER_INCOME.getCode(), surplus.getCategory());
        assertEquals(50_000L, surplus.getAmount());
    }

    @Test
    public void settlementCategories_excludedFromDebtLoanTotalsAndCreatePicker_butStillAffectWallets() {
        ArrayList<Category> selectableDebt = Category.getSelectableCategoriesForType(TransactionType.DEBT, "");
        assertEquals(3, selectableDebt.size());
        for (Category c : selectableDebt) {
            assertEquals(false, Category.isSettlementCategory(c.getCode()));
        }
        ArrayList<Category> editCollect = Category.getSelectableCategoriesForType(
                TransactionType.DEBT, Category.COLLECT_DEBT.getCode());
        assertEquals(4, editCollect.size());

        ArrayList<Category> selectableLoan = Category.getSelectableCategoriesForType(TransactionType.LOAN, "");
        assertEquals(2, selectableLoan.size());
        for (Category c : selectableLoan) {
            assertEquals(false, Category.isSettlementCategory(c.getCode()));
        }
        ArrayList<Category> editRepay = Category.getSelectableCategoriesForType(
                TransactionType.LOAN, Category.REPAY_DEBT.getCode());
        assertEquals(3, editRepay.size());

        ArrayList<Wallet> wallets = new ArrayList<>();
        wallets.add(new Wallet(1L, "Tiền mặt", WalletType.CASH.getCode(), 500_000L));

        ArrayList<Transaction> txs = new ArrayList<>();
        txs.add(new Transaction(1L, "Vay bạn", 200_000L, TransactionType.DEBT,
                Category.BORROW_PERSONAL.getCode(), "2026-12-01", 1L));
        txs.add(new Transaction(2L, "Trả nợ bạn", 200_000L, TransactionType.LOAN,
                Category.REPAY_DEBT.getCode(), "2026-12-05", 1L));
        txs.add(new Transaction(3L, "Cho vay A", 100_000L, TransactionType.LOAN,
                Category.LEND_PERSONAL.getCode(), "2026-12-02", 1L));
        txs.add(new Transaction(4L, "Thu hồi nợ A", 100_000L, TransactionType.DEBT,
                Category.COLLECT_DEBT.getCode(), "2026-12-06", 1L));

        // Dashboard debt/loan totals exclude settlement transactions
        assertEquals(200_000L, FinanceCalculator.calculateTotalDebt(txs));
        assertEquals(100_000L, FinanceCalculator.calculateTotalLoan(txs));

        // Wallet balance still includes both inflows and outflows: 500k + 200k - 200k - 100k + 100k = 500k
        ArrayList<WalletSummary> summaries = FinanceCalculator.calculateWalletSummaries(wallets, txs);
        assertEquals(500_000L, summaries.get(0).getCurrentBalance());
    }
}
