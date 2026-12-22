package com.example.pocketflow.business;

import org.junit.Test;
import static org.junit.Assert.*;
import java.time.LocalDate;

public class TransactionValidatorTest {
    @Test public void acceptsValidIncome() { assertNull(TransactionValidator.validate("Pay", "500", "INCOME", "Salary", LocalDate.now().toString())); }
    @Test public void rejectsMissingAndNonPositiveAmounts() {
        assertNotNull(TransactionValidator.validate(" ", "5", "INCOME", "Salary", LocalDate.now().toString()));
        assertNotNull(TransactionValidator.validate("Pay", "0", "INCOME", "Salary", LocalDate.now().toString()));
        assertNotNull(TransactionValidator.validate("Pay", "-2", "INCOME", "Salary", LocalDate.now().toString()));
    }
    @Test public void rejectsMismatchedCategoryAndFutureDate() {
        assertNotNull(TransactionValidator.validate("Pay", "5", "INCOME", "Food", LocalDate.now().toString()));
        assertNotNull(TransactionValidator.validate("Pay", "5", "INCOME", "Salary", LocalDate.now().plusDays(1).toString()));
    }
}
