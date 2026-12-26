package com.example.pocketflow.business;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.pocketflow.business.TransactionValidator.ErrorCode;
import com.example.pocketflow.business.TransactionValidator.ErrorField;
import com.example.pocketflow.business.TransactionValidator.ValidationResult;
import com.example.pocketflow.model.Category;
import com.example.pocketflow.model.TransactionType;
import com.example.pocketflow.model.Wallet;

import org.junit.Test;

import java.util.ArrayList;

public class TransactionValidatorTest {

    private static final String TODAY = "2026-12-22";

    @Test
    public void validIncomeAndExpense_pass() {
        ValidationResult income = TransactionValidator.validateTransaction(
                "Lương part-time",
                "3000000",
                TransactionType.INCOME,
                Category.SALARY.getCode(),
                TODAY,
                TODAY
        );
        assertTrue(income.isValid());
        assertEquals(3_000_000L, income.getParsedAmount());

        ValidationResult expense = TransactionValidator.validateTransaction(
                "Ăn trưa",
                "35000",
                TransactionType.EXPENSE,
                Category.FOOD.getCode(),
                "2026-12-01",
                TODAY
        );
        assertTrue(expense.isValid());
        assertEquals(35_000L, expense.getParsedAmount());
    }

    @Test
    public void emptyOrWhitespaceDescription_rejected() {
        ValidationResult empty = TransactionValidator.validateTransaction(
                "", "50000", TransactionType.EXPENSE, Category.FOOD.getCode(), TODAY, TODAY);
        assertFalse(empty.isValid());
        assertEquals(ErrorField.DESCRIPTION, empty.getField());
        assertEquals(ErrorCode.EMPTY_DESCRIPTION, empty.getErrorCode());

        ValidationResult spaces = TransactionValidator.validateTransaction(
                "   ", "50000", TransactionType.EXPENSE, Category.FOOD.getCode(), TODAY, TODAY);
        assertFalse(spaces.isValid());
        assertEquals(ErrorCode.EMPTY_DESCRIPTION, spaces.getErrorCode());
    }

    @Test
    public void descriptionTooLong_rejected() {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < TransactionValidator.MAX_DESCRIPTION_LENGTH + 1; i++) {
            builder.append('a');
        }
        ValidationResult result = TransactionValidator.validateTransaction(
                builder.toString(), "50000", TransactionType.EXPENSE, Category.FOOD.getCode(), TODAY, TODAY);
        assertFalse(result.isValid());
        assertEquals(ErrorField.DESCRIPTION, result.getField());
        assertEquals(ErrorCode.DESCRIPTION_TOO_LONG, result.getErrorCode());
    }

    @Test
    public void invalidAmounts_rejected() {
        assertAmountError("", ErrorCode.EMPTY_AMOUNT);
        assertAmountError("0", ErrorCode.AMOUNT_NOT_POSITIVE);
        assertAmountError("-5000", ErrorCode.AMOUNT_NOT_POSITIVE);
        assertAmountError("abc", ErrorCode.INVALID_AMOUNT);
        assertAmountError("12.5", ErrorCode.INVALID_AMOUNT);
        assertAmountError("1000000000000", ErrorCode.AMOUNT_TOO_LARGE);
        assertAmountError("99999999999999999999999", ErrorCode.AMOUNT_TOO_LARGE);
    }

    private void assertAmountError(String rawAmount, ErrorCode expected) {
        ValidationResult result = TransactionValidator.validateTransaction(
                "Test", rawAmount, TransactionType.EXPENSE, Category.FOOD.getCode(), TODAY, TODAY);
        assertFalse(result.isValid());
        assertEquals(ErrorField.AMOUNT, result.getField());
        assertEquals(expected, result.getErrorCode());
    }

    @Test
    public void invalidTypeOrMismatchedCategory_rejected() {
        ValidationResult badType = TransactionValidator.validateTransaction(
                "Test", "10000", "TRANSFER", Category.FOOD.getCode(), TODAY, TODAY);
        assertFalse(badType.isValid());
        assertEquals(ErrorField.TYPE, badType.getField());
        assertEquals(ErrorCode.INVALID_TYPE, badType.getErrorCode());

        ValidationResult emptyCat = TransactionValidator.validateTransaction(
                "Test", "10000", TransactionType.EXPENSE, "", TODAY, TODAY);
        assertFalse(emptyCat.isValid());
        assertEquals(ErrorField.CATEGORY, emptyCat.getField());
        assertEquals(ErrorCode.EMPTY_CATEGORY, emptyCat.getErrorCode());

        ValidationResult mismatched = TransactionValidator.validateTransaction(
                "Test", "10000", TransactionType.INCOME, Category.FOOD.getCode(), TODAY, TODAY);
        assertFalse(mismatched.isValid());
        assertEquals(ErrorField.CATEGORY, mismatched.getField());
        assertEquals(ErrorCode.INVALID_CATEGORY_FOR_TYPE, mismatched.getErrorCode());
    }

    @Test
    public void futureOrMalformedDate_rejected() {
        ValidationResult future = TransactionValidator.validateTransaction(
                "Test", "10000", TransactionType.EXPENSE, Category.FOOD.getCode(), "2026-12-23", TODAY);
        assertFalse(future.isValid());
        assertEquals(ErrorField.DATE, future.getField());
        assertEquals(ErrorCode.FUTURE_DATE, future.getErrorCode());

        ValidationResult invalidCalendar = TransactionValidator.validateTransaction(
                "Test", "10000", TransactionType.EXPENSE, Category.FOOD.getCode(), "2026-02-30", TODAY);
        assertFalse(invalidCalendar.isValid());
        assertEquals(ErrorField.DATE, invalidCalendar.getField());
        assertEquals(ErrorCode.INVALID_DATE, invalidCalendar.getErrorCode());

        ValidationResult malformed = TransactionValidator.validateTransaction(
                "Test", "10000", TransactionType.EXPENSE, Category.FOOD.getCode(), "22/12/2026", TODAY);
        assertFalse(malformed.isValid());
        assertEquals(ErrorCode.INVALID_DATE, malformed.getErrorCode());
    }

    @Test
    public void budgetValidation_handlesZeroPositiveAndInvalid() {
        ValidationResult zero = TransactionValidator.validateBudget("0");
        assertTrue(zero.isValid());
        assertEquals(0L, zero.getParsedAmount());

        ValidationResult positive = TransactionValidator.validateBudget("2000000");
        assertTrue(positive.isValid());
        assertEquals(2_000_000L, positive.getParsedAmount());

        ValidationResult empty = TransactionValidator.validateBudget("  ");
        assertFalse(empty.isValid());
        assertEquals(ErrorCode.EMPTY_BUDGET, empty.getErrorCode());

        ValidationResult negative = TransactionValidator.validateBudget("-100");
        assertFalse(negative.isValid());
        assertEquals(ErrorCode.NEGATIVE_BUDGET, negative.getErrorCode());

        ValidationResult nonNumeric = TransactionValidator.validateBudget("hai trieu");
        assertFalse(nonNumeric.isValid());
        assertEquals(ErrorCode.INVALID_BUDGET, nonNumeric.getErrorCode());

        ValidationResult tooLarge = TransactionValidator.validateBudget("1000000000000");
        assertFalse(tooLarge.isValid());
        assertEquals(ErrorCode.BUDGET_TOO_LARGE, tooLarge.getErrorCode());
    }

    @Test
    public void debtAndLoanTransactions_validateCategoriesProperly() {
        ValidationResult validDebt = TransactionValidator.validateTransaction(
                "Vay bạn", "200000", TransactionType.DEBT, Category.BORROW_PERSONAL.getCode(), TODAY, TODAY);
        assertTrue(validDebt.isValid());
        assertEquals(200_000L, validDebt.getParsedAmount());

        ValidationResult validLoan = TransactionValidator.validateTransaction(
                "Cho bạn mượn", "100000", TransactionType.LOAN, Category.LEND_PERSONAL.getCode(), TODAY, TODAY);
        assertTrue(validLoan.isValid());
        assertEquals(100_000L, validLoan.getParsedAmount());

        ValidationResult mismatch = TransactionValidator.validateTransaction(
                "Sai loại", "100000", TransactionType.DEBT, Category.LEND_PERSONAL.getCode(), TODAY, TODAY);
        assertFalse(mismatch.isValid());
        assertEquals(ErrorCode.INVALID_CATEGORY_FOR_TYPE, mismatch.getErrorCode());
    }

    @Test
    public void walletValidation_handlesDefaultsAndErrors() {
        ValidationResult defaultZero = TransactionValidator.validateWallet("Vietcombank", "BANK", "");
        assertTrue(defaultZero.isValid());
        assertEquals(0L, defaultZero.getParsedAmount());

        ValidationResult positive = TransactionValidator.validateWallet("Tiền mặt", "CASH", "500000");
        assertTrue(positive.isValid());
        assertEquals(500_000L, positive.getParsedAmount());

        ValidationResult emptyName = TransactionValidator.validateWallet("   ", "CASH", "0");
        assertFalse(emptyName.isValid());
        assertEquals(ErrorField.WALLET_NAME, emptyName.getField());
        assertEquals(ErrorCode.EMPTY_WALLET_NAME, emptyName.getErrorCode());

        StringBuilder tooLong = new StringBuilder();
        for (int i = 0; i < TransactionValidator.MAX_WALLET_NAME_LENGTH + 1; i++) {
            tooLong.append('w');
        }
        ValidationResult longName = TransactionValidator.validateWallet(tooLong.toString(), "CASH", "0");
        assertFalse(longName.isValid());
        assertEquals(ErrorCode.WALLET_NAME_TOO_LONG, longName.getErrorCode());

        ValidationResult badType = TransactionValidator.validateWallet("Ví X", "CRYPTO", "0");
        assertFalse(badType.isValid());
        assertEquals(ErrorCode.INVALID_WALLET_TYPE, badType.getErrorCode());

        ValidationResult negative = TransactionValidator.validateWallet("Ví X", "EWALLET", "-50");
        assertFalse(negative.isValid());
        assertEquals(ErrorCode.NEGATIVE_WALLET_BALANCE, negative.getErrorCode());
    }

    @Test
    public void validateActualWalletBalance_acceptsSignedValidAndRejectsInvalid() {
        ValidationResult zero = TransactionValidator.validateActualWalletBalance("0");
        assertTrue(zero.isValid());
        assertEquals(0L, zero.getParsedAmount());

        ValidationResult positive = TransactionValidator.validateActualWalletBalance("250000");
        assertTrue(positive.isValid());
        assertEquals(250_000L, positive.getParsedAmount());

        ValidationResult negative = TransactionValidator.validateActualWalletBalance("-50000");
        assertTrue(negative.isValid());
        assertEquals(-50_000L, negative.getParsedAmount());

        ValidationResult empty = TransactionValidator.validateActualWalletBalance("  ");
        assertFalse(empty.isValid());
        assertEquals(ErrorCode.INVALID_WALLET_BALANCE, empty.getErrorCode());

        ValidationResult text = TransactionValidator.validateActualWalletBalance("abc");
        assertFalse(text.isValid());
        assertEquals(ErrorCode.INVALID_WALLET_BALANCE, text.getErrorCode());

        ValidationResult tooLarge = TransactionValidator.validateActualWalletBalance("1000000000000");
        assertFalse(tooLarge.isValid());
        assertEquals(ErrorCode.WALLET_BALANCE_TOO_LARGE, tooLarge.getErrorCode());

        ValidationResult tooSmall = TransactionValidator.validateActualWalletBalance("-1000000000000");
        assertFalse(tooSmall.isValid());
        assertEquals(ErrorCode.WALLET_BALANCE_TOO_LARGE, tooSmall.getErrorCode());
    }

    @Test
    public void walletDuplicateValidation_blocksDuplicateAndAllowsSelfEdit() {
        ArrayList<Wallet> existing = new ArrayList<>();
        existing.add(new Wallet(1L, "Tiền mặt", "CASH", 0L));
        existing.add(new Wallet(2L, "Vietcombank", "BANK", 500_000L));

        // Exact duplicate on create
        ValidationResult exact = TransactionValidator.validateWallet("Tiền mặt", "CASH", "0", existing, -1L);
        assertFalse(exact.isValid());
        assertEquals(ErrorField.WALLET_NAME, exact.getField());
        assertEquals(ErrorCode.DUPLICATE_WALLET_NAME, exact.getErrorCode());

        // Case-insensitive + extra whitespace duplicate on create
        ValidationResult caseAndSpace = TransactionValidator.validateWallet("  tiền   mặt ", "CASH", "0", existing, -1L);
        assertFalse(caseAndSpace.isValid());
        assertEquals(ErrorCode.DUPLICATE_WALLET_NAME, caseAndSpace.getErrorCode());

        // ASCII case-insensitive duplicate
        ValidationResult vcbDup = TransactionValidator.validateWallet("vietcombank", "BANK", "0", existing, -1L);
        assertFalse(vcbDup.isValid());
        assertEquals(ErrorCode.DUPLICATE_WALLET_NAME, vcbDup.getErrorCode());

        // Editing self keeps same name -> allowed
        ValidationResult selfEdit = TransactionValidator.validateWallet("Tiền mặt", "EWALLET", "100000", existing, 1L);
        assertTrue(selfEdit.isValid());

        // Renaming wallet 1 to wallet 2's name -> blocked
        ValidationResult renameToOther = TransactionValidator.validateWallet("Vietcombank", "CASH", "0", existing, 1L);
        assertFalse(renameToOther.isValid());
        assertEquals(ErrorCode.DUPLICATE_WALLET_NAME, renameToOther.getErrorCode());

        // New unique name -> allowed
        ValidationResult unique = TransactionValidator.validateWallet("MoMo", "EWALLET", "0", existing, -1L);
        assertTrue(unique.isValid());
    }

    @Test
    public void suggestUniqueWalletName_appendsIncrementingSuffixWhenTaken() {
        ArrayList<Wallet> existing = new ArrayList<>();
        existing.add(new Wallet(1L, "Tiền mặt", "CASH", 0L));
        existing.add(new Wallet(2L, "Tiền mặt 2", "CASH", 0L));

        assertEquals("Tiền mặt 3", TransactionValidator.suggestUniqueWalletName("Tiền mặt", existing));
        assertEquals("MoMo", TransactionValidator.suggestUniqueWalletName("MoMo", existing));
    }
}
