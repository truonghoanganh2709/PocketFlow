package com.example.pocketflow.activity;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.example.pocketflow.R;
import com.example.pocketflow.business.TransactionValidator;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.repository.TransactionRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;

public class AddEditTransactionActivity extends AppCompatActivity {
    public static final String EXTRA_TRANSACTION_ID = "transaction_id";
    private static final String[] INCOME_KEYS = {"Salary", "Bonus", "Investment", "Other income"};
    private static final String[] EXPENSE_KEYS = {"Food", "Transportation", "Shopping", "Entertainment", "Bills", "Healthcare", "Education", "Other expenses"};
    private EditText description, amount;
    private Spinner type, category;
    private Button dateButton, deleteButton;
    private LocalDate selectedDate = LocalDate.now();
    private TransactionRepository transactions;
    private long transactionId = -1;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state); setContentView(R.layout.activity_add_edit_transaction);
        transactions = new TransactionRepository(this);
        description = findViewById(R.id.descriptionInput); amount = findViewById(R.id.amountInput);
        type = findViewById(R.id.typeSpinner); category = findViewById(R.id.categorySpinner);
        dateButton = findViewById(R.id.dateButton); deleteButton = findViewById(R.id.deleteButton);
        type.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, new String[]{getString(R.string.income), getString(R.string.expense)}));
        type.setOnItemSelectedListener(new SimpleSelectionListener(() -> updateCategories(0)));
        updateCategories(0); updateDateButton();
        transactionId = getIntent().getLongExtra(EXTRA_TRANSACTION_ID, -1);
        if (transactionId >= 0) loadTransaction();
        findViewById(R.id.saveButton).setOnClickListener(v -> save());
        findViewById(R.id.cancelButton).setOnClickListener(v -> finish());
        dateButton.setOnClickListener(v -> chooseDate());
        deleteButton.setOnClickListener(v -> confirmDelete());
    }
    private void updateCategories(int selection) {
        String[] labels = getResources().getStringArray(type.getSelectedItemPosition() == 0 ? R.array.income_categories : R.array.expense_categories);
        category.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, labels));
        if (selection < labels.length) category.setSelection(selection);
    }
    private void loadTransaction() {
        try {
            Transaction t = transactions.getById(transactionId);
            if (t == null) { Toast.makeText(this, R.string.transaction_missing, Toast.LENGTH_LONG).show(); finish(); return; }
            description.setText(t.getDescription()); amount.setText(String.valueOf(t.getAmount()));
            type.setSelection("INCOME".equals(t.getType()) ? 0 : 1); updateCategories(0);
            String[] keys = "INCOME".equals(t.getType()) ? INCOME_KEYS : EXPENSE_KEYS;
            for (int i = 0; i < keys.length; i++) if (keys[i].equals(t.getCategory())) category.setSelection(i);
            selectedDate = LocalDate.parse(t.getDate()); updateDateButton(); deleteButton.setVisibility(android.view.View.VISIBLE);
        } catch (RuntimeException e) { Toast.makeText(this, R.string.storage_error, Toast.LENGTH_LONG).show(); finish(); }
    }
    private void chooseDate() {
        DatePickerDialog dialog = new DatePickerDialog(this, (view, year, month, day) -> { selectedDate = LocalDate.of(year, month + 1, day); updateDateButton(); }, selectedDate.getYear(), selectedDate.getMonthValue() - 1, selectedDate.getDayOfMonth());
        dialog.getDatePicker().setMaxDate(System.currentTimeMillis()); dialog.show();
    }
    private void updateDateButton() { dateButton.setText(getString(R.string.date) + ": " + selectedDate); }
    private void save() {
        String txType = type.getSelectedItemPosition() == 0 ? "INCOME" : "EXPENSE";
        String[] keys = "INCOME".equals(txType) ? INCOME_KEYS : EXPENSE_KEYS;
        String error = TransactionValidator.validate(description.getText().toString(), amount.getText().toString(), txType, keys[category.getSelectedItemPosition()], selectedDate.toString());
        if (error != null) { Toast.makeText(this, validationMessage(error), Toast.LENGTH_LONG).show(); return; }
        try {
            Transaction t = new Transaction(transactionId, description.getText().toString().trim(), Long.parseLong(amount.getText().toString().trim()), txType, keys[category.getSelectedItemPosition()], selectedDate.toString());
            if (transactionId < 0) {
                transactionId = transactions.insert(t);
                if (transactions.getById(transactionId) == null) throw new IllegalStateException("Inserted transaction could not be read back");
            } else if (!transactions.update(t) || transactions.getById(transactionId) == null) throw new IllegalStateException("Update failed");
            setResult(RESULT_OK, new Intent().putExtra(EXTRA_TRANSACTION_ID, transactionId)); Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show(); finish();
        } catch (RuntimeException e) { Toast.makeText(this, R.string.storage_error, Toast.LENGTH_LONG).show(); }
    }
    private void confirmDelete() {
        new AlertDialog.Builder(this).setTitle(R.string.delete_confirm_title).setMessage(R.string.delete_confirm_message)
                .setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss())
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    try { if (!transactions.delete(transactionId)) throw new IllegalStateException("Delete failed"); setResult(RESULT_OK); Toast.makeText(this, R.string.deleted, Toast.LENGTH_SHORT).show(); finish(); }
                    catch (RuntimeException e) { Toast.makeText(this, R.string.storage_error, Toast.LENGTH_LONG).show(); }
                }).show();
    }
    @Override protected void onDestroy() { transactions.close(); super.onDestroy(); }

    private int validationMessage(String error) {
        switch (error) {
            case TransactionValidator.ERROR_REQUIRED: return R.string.transaction_error_required;
            case TransactionValidator.ERROR_AMOUNT_FORMAT: return R.string.transaction_error_amount_format;
            case TransactionValidator.ERROR_AMOUNT_NOT_POSITIVE: return R.string.transaction_error_amount_not_positive;
            case TransactionValidator.ERROR_TYPE: return R.string.transaction_error_type;
            case TransactionValidator.ERROR_CATEGORY: return R.string.transaction_error_category;
            case TransactionValidator.ERROR_FUTURE_DATE: return R.string.transaction_error_future_date;
            case TransactionValidator.ERROR_DATE_FORMAT: return R.string.transaction_error_date_format;
            default: return R.string.transaction_error_generic;
        }
    }

    private static final class SimpleSelectionListener implements android.widget.AdapterView.OnItemSelectedListener {
        private final Runnable action; private boolean first = true;
        SimpleSelectionListener(Runnable action) { this.action = action; }
        @Override public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) { if (first) first = false; else action.run(); }
        @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
    }
}
