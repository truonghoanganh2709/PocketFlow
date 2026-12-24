package com.example.pocketflow.database;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.pocketflow.model.Category;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.model.TransactionType;
import com.example.pocketflow.model.Wallet;
import com.example.pocketflow.model.WalletType;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;

@RunWith(AndroidJUnit4.class)
public class TransactionDatabaseHelperTest {

    private static final String TEST_DB_NAME = "pocketflow_test.db";
    private Context context;
    private TransactionDatabaseHelper dbHelper;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(TEST_DB_NAME);
        dbHelper = new TransactionDatabaseHelper(context, TEST_DB_NAME);
    }

    @After
    public void tearDown() {
        if (dbHelper != null) {
            dbHelper.close();
        }
        context.deleteDatabase(TEST_DB_NAME);
    }

    @Test
    public void crudAndPersistenceAcrossReopen_workCorrectly() {
        Transaction income = new Transaction("Lương", 3_000_000L, TransactionType.INCOME,
                Category.SALARY.getCode(), "2026-12-01");
        long incomeId = dbHelper.insertTransaction(income);
        assertTrue(incomeId > 0L);

        Transaction expense = new Transaction("Ăn trưa", 35_000L, TransactionType.EXPENSE,
                Category.FOOD.getCode(), "2026-12-05");
        long expenseId = dbHelper.insertTransaction(expense);
        assertTrue(expenseId > 0L);

        // Close and reopen to verify SQLite persistence
        dbHelper.close();
        dbHelper = new TransactionDatabaseHelper(context, TEST_DB_NAME);

        ArrayList<Transaction> all = dbHelper.getAllTransactions();
        assertFalse(dbHelper.didLastReadFail());
        assertEquals(2, all.size());
        // Newest date first
        assertEquals(expenseId, all.get(0).getId());
        assertEquals(incomeId, all.get(1).getId());

        assertEquals(1, dbHelper.getTransactionsByType(TransactionType.INCOME).size());
        assertEquals(1, dbHelper.getTransactionsByType(TransactionType.EXPENSE).size());

        // Update existing row without duplicating
        expense.setAmount(50_000L);
        expense.setDescription("Ăn trưa và nước");
        assertTrue(dbHelper.updateTransaction(expense));
        assertEquals(2, dbHelper.getAllTransactions().size());
        Transaction reloaded = dbHelper.getTransactionById(expenseId);
        assertNotNull(reloaded);
        assertEquals(50_000L, reloaded.getAmount());
        assertEquals("Ăn trưa và nước", reloaded.getDescription());

        // Delete
        assertTrue(dbHelper.deleteTransaction(incomeId));
        assertNull(dbHelper.getTransactionById(incomeId));
        assertEquals(1, dbHelper.getAllTransactions().size());
    }

    @Test
    public void constraintViolation_returnsFailureWithoutCrashing() {
        Transaction invalid = new Transaction("Bad", 0L, TransactionType.EXPENSE,
                Category.FOOD.getCode(), "2026-12-05");
        long result = dbHelper.insertTransaction(invalid);
        assertEquals(-1L, result);
        assertEquals(0, dbHelper.getAllTransactions().size());
    }

    @Test
    public void walletsAndDebtLoanTransactions_persistAndReassignOnDelete() {
        ArrayList<Wallet> starter = dbHelper.getAllWallets();
        assertEquals(3, starter.size());

        Wallet custom = new Wallet("MoMo", WalletType.EWALLET.getCode(), 300_000L);
        long customId = dbHelper.insertWallet(custom);
        assertTrue(customId > 0L);

        Transaction debt = new Transaction("Vay bạn", 200_000L, TransactionType.DEBT,
                Category.BORROW_PERSONAL.getCode(), "2026-12-10", customId);
        long debtId = dbHelper.insertTransaction(debt);
        assertTrue(debtId > 0L);
        assertEquals(1, dbHelper.getTransactionCountForWallet(customId));

        Transaction loadedDebt = dbHelper.getTransactionById(debtId);
        assertNotNull(loadedDebt);
        assertEquals(customId, loadedDebt.getWalletId());
        assertEquals(TransactionType.DEBT, loadedDebt.getType());

        // Delete custom wallet -> transaction reassigned to wallet 1
        assertTrue(dbHelper.deleteWallet(customId, 1L));
        assertNull(dbHelper.getWalletById(customId));
        assertEquals(1L, dbHelper.getTransactionById(debtId).getWalletId());
        // Số dư ban đầu của ví bị xóa được cộng vào ví nhận, tổng tài sản không đổi
        assertEquals(300_000L, dbHelper.getWalletById(1L).getInitialBalance());
    }

    @Test
    public void debtDueDateAndAtomicSettlement_persistCorrectly() {
        Transaction debt = new Transaction(0L, "Vay tiền sách", 200_000L, TransactionType.DEBT,
                Category.BORROW_PERSONAL.getCode(), "2026-12-10", 1L, "2026-12-28", false);
        long debtId = dbHelper.insertTransaction(debt);
        assertTrue(debtId > 0L);

        Transaction reloaded = dbHelper.getTransactionById(debtId);
        assertNotNull(reloaded);
        assertEquals("2026-12-28", reloaded.getDueDate());
        assertFalse(reloaded.isSettled());

        Transaction settlement = new Transaction(0L, "Trả nợ: Vay tiền sách", 200_000L, TransactionType.LOAN,
                Category.REPAY_DEBT.getCode(), "2026-12-24", 1L, null, true);
        assertTrue(dbHelper.settleDebtOrLoanTransaction(debtId, settlement));
        assertTrue(settlement.getId() > 0L);

        Transaction settledReloaded = dbHelper.getTransactionById(debtId);
        assertNotNull(settledReloaded);
        assertTrue(settledReloaded.isSettled());
        assertEquals("2026-12-28", settledReloaded.getDueDate());

        Transaction settlementReloaded = dbHelper.getTransactionById(settlement.getId());
        assertNotNull(settlementReloaded);
        assertEquals(Category.REPAY_DEBT.getCode(), settlementReloaded.getCategory());
        assertTrue(settlementReloaded.isSettled());

        // Tất toán lần hai phải bị từ chối, không tạo thêm giao dịch đối ứng
        Transaction duplicate = new Transaction(0L, "Trả nợ: Vay tiền sách", 200_000L, TransactionType.LOAN,
                Category.REPAY_DEBT.getCode(), "2026-12-24", 1L, null, true);
        assertFalse(dbHelper.settleDebtOrLoanTransaction(debtId, duplicate));
        assertEquals(2, dbHelper.getAllTransactions().size());
    }

    @Test
    public void updateAndSettle_savesEditAndCreatesSettlement() {
        long loanId = dbHelper.insertTransaction(new Transaction(0L, "Cho bạn vay", 100_000L, TransactionType.LOAN,
                Category.LEND_PERSONAL.getCode(), "2026-12-10", 1L, null, false));

        Transaction edited = new Transaction(loanId, "Cho bạn vay ăn trưa", 120_000L, TransactionType.LOAN,
                Category.LEND_PERSONAL.getCode(), "2026-12-10", 1L, null, true);
        Transaction settlement = new Transaction(0L, "Thu nợ: Cho bạn vay ăn trưa", 120_000L, TransactionType.DEBT,
                Category.COLLECT_DEBT.getCode(), "2026-12-24", 1L, null, true);
        assertTrue(dbHelper.updateAndSettleTransaction(edited, settlement));

        Transaction reloaded = dbHelper.getTransactionById(loanId);
        assertEquals(120_000L, reloaded.getAmount());
        assertEquals("Cho bạn vay ăn trưa", reloaded.getDescription());
        assertTrue(reloaded.isSettled());
        assertEquals(2, dbHelper.getAllTransactions().size());
    }
}
