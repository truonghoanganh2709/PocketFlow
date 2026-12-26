package com.example.pocketflow.activity;

import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.DatePicker;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.pocketflow.R;
import com.example.pocketflow.business.FinanceCalculator;
import com.example.pocketflow.business.TransactionValidator;
import com.example.pocketflow.database.TransactionDatabaseHelper;
import com.example.pocketflow.model.Category;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.model.TransactionType;
import com.example.pocketflow.model.Wallet;
import com.example.pocketflow.model.WalletSummary;
import com.example.pocketflow.util.CurrencyUtils;
import com.example.pocketflow.util.DateUtils;
import com.example.pocketflow.util.EdgeToEdgeUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * Màn hình Thêm mới hoặc Chỉnh sửa một giao dịch.
 */
public class AddEditTransactionActivity extends AppCompatActivity {

    public static final String EXTRA_TRANSACTION_ID = "transaction_id";

    private static final String STATE_EDITING_ID = "state_editing_id";
    private static final String STATE_TYPE = "state_type";
    private static final String STATE_CATEGORY = "state_category";
    private static final String STATE_ISO_DATE = "state_iso_date";
    private static final String STATE_WALLET_ID = "state_wallet_id";
    private static final String STATE_DUE_DATE = "state_due_date";
    private static final String STATE_SETTLED = "state_settled";

    private TransactionDatabaseHelper databaseHelper;

    private TextView tvFormTitle;
    private RadioGroup rgTransactionType;
    private RadioButton rbExpense;
    private RadioButton rbIncome;
    private RadioButton rbDebt;
    private RadioButton rbLoan;
    private TextInputLayout tilAmount;
    private TextInputEditText etAmount;
    private TextInputLayout tilDescription;
    private TextInputEditText etDescription;
    private Spinner spinnerCategory;
    private Spinner spinnerWallet;
    private TextView tvCategoryError;
    private MaterialCardView cardDatePicker;
    private TextView tvSelectedDate;
    private TextView tvDateError;
    private LinearLayout layoutDueDateSection;
    private MaterialCardView cardDueDatePicker;
    private TextView tvSelectedDueDate;
    private ImageButton btnClearDueDate;
    private CheckBox cbSettled;
    private MaterialButton btnSaveTransaction;
    private MaterialButton btnCancelTransaction;
    private MaterialButton btnDeleteTransaction;

    private long editingId = -1L;
    private Transaction existingTransaction = null;
    private String selectedType = TransactionType.EXPENSE;
    private String selectedCategoryCode = "";
    private String selectedIsoDate = "";
    private String selectedDueDate = null;
    private boolean isSettled = false;
    private long selectedWalletId = Transaction.DEFAULT_WALLET_ID;
    private ArrayList<Category> currentCategories = new ArrayList<>();
    private ArrayList<Wallet> availableWallets = new ArrayList<>();
    private final Map<Long, Long> walletBalanceMap = new HashMap<>();
    private final Map<Long, String> walletNameMap = new HashMap<>();
    private boolean isBindingType = false;
    private boolean isSaving = false;
    private AlertDialog deleteDialog;
    private AlertDialog warningDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_transaction);

        databaseHelper = new TransactionDatabaseHelper(this);
        bindViews();
        EdgeToEdgeUtils.applySystemBarInsets(
                this,
                findViewById(R.id.topBar),
                findViewById(R.id.scrollForm),
                null
        );

        if (savedInstanceState != null) {
            editingId = savedInstanceState.getLong(STATE_EDITING_ID, -1L);
            selectedType = savedInstanceState.getString(STATE_TYPE, TransactionType.EXPENSE);
            selectedCategoryCode = savedInstanceState.getString(STATE_CATEGORY, "");
            selectedIsoDate = savedInstanceState.getString(STATE_ISO_DATE, DateUtils.getTodayIsoDate());
            selectedWalletId = savedInstanceState.getLong(STATE_WALLET_ID, Transaction.DEFAULT_WALLET_ID);
            selectedDueDate = savedInstanceState.getString(STATE_DUE_DATE, null);
            isSettled = savedInstanceState.getBoolean(STATE_SETTLED, false);
            if (isEditMode()) {
                existingTransaction = databaseHelper.getTransactionById(editingId);
            }

            configureModeHeader();
            applyTypeSelection(selectedType, selectedCategoryCode);
            loadWallets(selectedWalletId);
            updateDateDisplay();
            updateDueDateDisplay();
            cbSettled.setChecked(isSettled);
            updateDueDateSectionVisibility();
        } else {
            editingId = getIntent().getLongExtra(EXTRA_TRANSACTION_ID, -1L);
            if (isEditMode()) {
                Transaction existing = databaseHelper.getTransactionById(editingId);
                if (existing == null) {
                    int messageRes = databaseHelper.didLastReadFail()
                            ? R.string.toast_storage_read_failed
                            : R.string.toast_transaction_not_found;
                    Toast.makeText(this, messageRes, Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                existingTransaction = existing;
                configureModeHeader();
                etDescription.setText(existing.getDescription());
                etAmount.setText(String.valueOf(existing.getAmount()));
                selectedType = existing.getType();
                selectedCategoryCode = existing.getCategory();
                selectedIsoDate = existing.getDate();
                selectedDueDate = existing.getDueDate();
                isSettled = existing.isSettled();
                selectedWalletId = existing.getWalletId();
                applyTypeSelection(selectedType, selectedCategoryCode);
                loadWallets(selectedWalletId);
                updateDateDisplay();
                updateDueDateDisplay();
                cbSettled.setChecked(isSettled);
                updateDueDateSectionVisibility();
            } else {
                configureModeHeader();
                selectedType = TransactionType.EXPENSE;
                selectedIsoDate = DateUtils.getTodayIsoDate();
                selectedDueDate = null;
                isSettled = false;
                selectedWalletId = Transaction.DEFAULT_WALLET_ID;
                applyTypeSelection(selectedType, "");
                loadWallets(selectedWalletId);
                updateDateDisplay();
                updateDueDateDisplay();
                cbSettled.setChecked(false);
                updateDueDateSectionVisibility();
            }
        }

        setupListeners();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(STATE_EDITING_ID, editingId);
        outState.putString(STATE_TYPE, selectedType);
        outState.putString(STATE_CATEGORY, selectedCategoryCode);
        outState.putString(STATE_ISO_DATE, selectedIsoDate);
        outState.putLong(STATE_WALLET_ID, selectedWalletId);
        if (selectedDueDate != null) {
            outState.putString(STATE_DUE_DATE, selectedDueDate);
        }
        outState.putBoolean(STATE_SETTLED, cbSettled != null && cbSettled.isChecked());
    }

    @Override
    protected void onDestroy() {
        if (deleteDialog != null && deleteDialog.isShowing()) {
            deleteDialog.dismiss();
        }
        if (warningDialog != null && warningDialog.isShowing()) {
            warningDialog.dismiss();
        }
        databaseHelper.close();
        super.onDestroy();
    }

    private boolean isEditMode() {
        return editingId > 0L;
    }

    private void bindViews() {
        tvFormTitle = findViewById(R.id.tvFormTitle);
        rgTransactionType = findViewById(R.id.rgTransactionType);
        rbExpense = findViewById(R.id.rbExpense);
        rbIncome = findViewById(R.id.rbIncome);
        rbDebt = findViewById(R.id.rbDebt);
        rbLoan = findViewById(R.id.rbLoan);
        tilAmount = findViewById(R.id.tilAmount);
        etAmount = findViewById(R.id.etAmount);
        tilDescription = findViewById(R.id.tilDescription);
        etDescription = findViewById(R.id.etDescription);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        spinnerWallet = findViewById(R.id.spinnerWallet);
        tvCategoryError = findViewById(R.id.tvCategoryError);
        cardDatePicker = findViewById(R.id.cardDatePicker);
        tvSelectedDate = findViewById(R.id.tvSelectedDate);
        tvDateError = findViewById(R.id.tvDateError);
        layoutDueDateSection = findViewById(R.id.layoutDueDateSection);
        cardDueDatePicker = findViewById(R.id.cardDueDatePicker);
        tvSelectedDueDate = findViewById(R.id.tvSelectedDueDate);
        btnClearDueDate = findViewById(R.id.btnClearDueDate);
        cbSettled = findViewById(R.id.cbSettled);
        btnSaveTransaction = findViewById(R.id.btnSaveTransaction);
        btnCancelTransaction = findViewById(R.id.btnCancelTransaction);
        btnDeleteTransaction = findViewById(R.id.btnDeleteTransaction);
    }

    private void configureModeHeader() {
        if (isEditMode()) {
            tvFormTitle.setText(R.string.title_edit_transaction);
            btnDeleteTransaction.setVisibility(View.VISIBLE);
        } else {
            tvFormTitle.setText(R.string.title_add_transaction);
            btnDeleteTransaction.setVisibility(View.GONE);
        }
    }

    private void applyTypeSelection(String type, String preferredCategoryCode) {
        isBindingType = true;
        selectedType = TransactionType.isValidType(type) ? type : TransactionType.EXPENSE;
        if (TransactionType.INCOME.equals(selectedType)) {
            rbIncome.setChecked(true);
        } else if (TransactionType.DEBT.equals(selectedType)) {
            rbDebt.setChecked(true);
        } else if (TransactionType.LOAN.equals(selectedType)) {
            rbLoan.setChecked(true);
        } else {
            rbExpense.setChecked(true);
        }
        isBindingType = false;
        loadCategoriesForType(selectedType, preferredCategoryCode);
    }

    private void loadWallets(long preferredWalletId) {
        availableWallets = databaseHelper.getAllWallets();
        ArrayList<Transaction> allTransactions = databaseHelper.getAllTransactions();
        ArrayList<WalletSummary> summaries =
                FinanceCalculator.calculateWalletSummaries(availableWallets, allTransactions);

        walletBalanceMap.clear();
        walletNameMap.clear();
        ArrayList<String> labels = new ArrayList<>();
        int selectedIndex = 0;
        for (int i = 0; i < summaries.size(); i++) {
            WalletSummary summary = summaries.get(i);
            Wallet wallet = summary.getWallet();
            long balance = summary.getCurrentBalance();
            walletBalanceMap.put(wallet.getId(), balance);
            walletNameMap.put(wallet.getId(), wallet.getName());
            labels.add(getString(
                    R.string.wallet_spinner_item_format,
                    wallet.getName(),
                    CurrencyUtils.formatVnd(balance)
            ));
            if (wallet.getId() == preferredWalletId) {
                selectedIndex = i;
            }
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                R.layout.item_spinner_dark,
                labels
        );
        adapter.setDropDownViewResource(R.layout.item_spinner_dropdown_dark);
        spinnerWallet.setAdapter(adapter);
        if (!availableWallets.isEmpty()) {
            spinnerWallet.setSelection(selectedIndex, false);
            selectedWalletId = availableWallets.get(selectedIndex).getId();
        }
    }

    private void loadCategoriesForType(String type, String preferredCategoryCode) {
        currentCategories = Category.getSelectableCategoriesForType(type, preferredCategoryCode);
        ArrayList<String> labels = new ArrayList<>();
        int selectedIndex = 0;
        for (int i = 0; i < currentCategories.size(); i++) {
            Category category = currentCategories.get(i);
            labels.add(getString(category.getLabelResId()));
            if (category.getCode().equals(preferredCategoryCode)) {
                selectedIndex = i;
            }
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                R.layout.item_spinner_dark,
                labels
        );
        adapter.setDropDownViewResource(R.layout.item_spinner_dropdown_dark);
        spinnerCategory.setAdapter(adapter);

        if (!currentCategories.isEmpty()) {
            spinnerCategory.setSelection(selectedIndex, false);
            selectedCategoryCode = currentCategories.get(selectedIndex).getCode();
        } else {
            selectedCategoryCode = "";
        }
    }

    private void updateDateDisplay() {
        tvSelectedDate.setText(DateUtils.formatDisplayDate(selectedIsoDate));
    }

    private void updateDueDateDisplay() {
        if (selectedDueDate != null && !selectedDueDate.isEmpty()) {
            tvSelectedDueDate.setText(DateUtils.formatDisplayDate(selectedDueDate));
            btnClearDueDate.setVisibility(View.VISIBLE);
        } else {
            tvSelectedDueDate.setText("");
            btnClearDueDate.setVisibility(View.GONE);
        }
    }

    private boolean isCurrentTrackableDebtOrLoan() {
        return (TransactionType.DEBT.equals(selectedType) || TransactionType.LOAN.equals(selectedType))
                && !Category.isSettlementCategory(selectedCategoryCode);
    }

    private void updateDueDateSectionVisibility() {
        boolean show = isCurrentTrackableDebtOrLoan();
        layoutDueDateSection.setVisibility(show ? View.VISIBLE : View.GONE);
        cbSettled.setVisibility(show && isEditMode() ? View.VISIBLE : View.GONE);
        boolean alreadySettled = isEditMode() && existingTransaction != null && existingTransaction.isSettled();
        if (alreadySettled) {
            cbSettled.setChecked(true);
        }
        cbSettled.setEnabled(!alreadySettled);
        cbSettled.setAlpha(alreadySettled ? 0.6f : 1.0f);
    }

    private void setupListeners() {
        ImageButton btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        View.OnClickListener quickAddListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                long delta;
                if (v.getId() == R.id.btnQuick50k) {
                    delta = 50_000L;
                } else if (v.getId() == R.id.btnQuick100k) {
                    delta = 100_000L;
                } else {
                    delta = 500_000L;
                }
                long current = 0L;
                if (etAmount.getText() != null) {
                    String digits = etAmount.getText().toString().replaceAll("[^0-9]", "");
                    if (!digits.isEmpty()) {
                        try {
                            current = Long.parseLong(digits);
                        } catch (NumberFormatException ignored) {
                            current = 0L;
                        }
                    }
                }
                long updated = Math.min(999_999_999_999L, current + delta);
                String text = String.valueOf(updated);
                etAmount.setText(text);
                etAmount.setSelection(text.length());
            }
        };
        findViewById(R.id.btnQuick50k).setOnClickListener(quickAddListener);
        findViewById(R.id.btnQuick100k).setOnClickListener(quickAddListener);
        findViewById(R.id.btnQuick500k).setOnClickListener(quickAddListener);

        rgTransactionType.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                if (isBindingType) {
                    return;
                }
                String newType;
                if (checkedId == R.id.rbIncome) {
                    newType = TransactionType.INCOME;
                } else if (checkedId == R.id.rbDebt) {
                    newType = TransactionType.DEBT;
                } else if (checkedId == R.id.rbLoan) {
                    newType = TransactionType.LOAN;
                } else {
                    newType = TransactionType.EXPENSE;
                }
                if (!newType.equals(selectedType)) {
                    selectedType = newType;
                    tvCategoryError.setVisibility(View.GONE);
                    loadCategoriesForType(selectedType, "");
                    updateDueDateSectionVisibility();
                }
            }
        });

        spinnerCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < currentCategories.size()) {
                    selectedCategoryCode = currentCategories.get(position).getCode();
                    tvCategoryError.setVisibility(View.GONE);
                    updateDueDateSectionVisibility();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedCategoryCode = "";
            }
        });

        spinnerWallet.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < availableWallets.size()) {
                    selectedWalletId = availableWallets.get(position).getId();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        cardDatePicker.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDatePickerDialog();
            }
        });

        cardDueDatePicker.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDueDatePickerDialog();
            }
        });

        btnClearDueDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectedDueDate = null;
                updateDueDateDisplay();
            }
        });

        cbSettled.setOnCheckedChangeListener((buttonView, isChecked) -> isSettled = isChecked);

        btnSaveTransaction.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptSave();
            }
        });

        btnCancelTransaction.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        btnDeleteTransaction.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDeleteConfirmation();
            }
        });
    }

    private void showDatePickerDialog() {
        int[] parts = DateUtils.parseIsoDateParts(selectedIsoDate);
        if (parts == null) {
            parts = DateUtils.parseIsoDateParts(DateUtils.getTodayIsoDate());
        }
        DatePickerDialog dialog = new DatePickerDialog(
                this,
                new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                        selectedIsoDate = DateUtils.formatIsoDate(year, month + 1, dayOfMonth);
                        updateDateDisplay();
                        tvDateError.setVisibility(View.GONE);
                    }
                },
                parts[0],
                parts[1] - 1,
                parts[2]
        );
        dialog.getDatePicker().setMaxDate(DateUtils.getEndOfTodayMillis());
        dialog.show();
    }

    private void showDueDatePickerDialog() {
        int[] parts = DateUtils.parseIsoDateParts(selectedDueDate);
        if (parts == null) {
            parts = DateUtils.parseIsoDateParts(DateUtils.shiftIsoDate(DateUtils.getTodayIsoDate(), 7));
        }
        DatePickerDialog dialog = new DatePickerDialog(
                this,
                new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                        selectedDueDate = DateUtils.formatIsoDate(year, month + 1, dayOfMonth);
                        updateDueDateDisplay();
                    }
                },
                parts[0],
                parts[1] - 1,
                parts[2]
        );
        dialog.show();
    }

    private void attemptSave() {
        if (isSaving) {
            return;
        }
        clearErrors();

        String rawDescription = etDescription.getText() != null
                ? etDescription.getText().toString()
                : "";
        String rawAmount = etAmount.getText() != null
                ? etAmount.getText().toString()
                : "";
        String todayIso = DateUtils.getTodayIsoDate();

        TransactionValidator.ValidationResult result = TransactionValidator.validateTransaction(
                rawDescription,
                rawAmount,
                selectedType,
                selectedCategoryCode,
                selectedIsoDate,
                todayIso
        );

        if (!result.isValid()) {
            showValidationError(result.getField(), result.getErrorCode());
            return;
        }

        String dueDateToSave = null;
        boolean settledToSave = false;
        if (isCurrentTrackableDebtOrLoan()) {
            dueDateToSave = selectedDueDate;
            boolean alreadySettled = isEditMode() && existingTransaction != null && existingTransaction.isSettled();
            settledToSave = alreadySettled || (isEditMode() && cbSettled.isChecked());
        } else if (Category.isSettlementCategory(selectedCategoryCode)) {
            dueDateToSave = null;
            settledToSave = true;
        }

        Transaction transaction = new Transaction(
                0L,
                rawDescription.trim(),
                result.getParsedAmount(),
                selectedType,
                selectedCategoryCode,
                selectedIsoDate,
                selectedWalletId,
                dueDateToSave,
                settledToSave
        );

        if (!TransactionType.isCashInflow(selectedType)) {
            Long mappedBalance = walletBalanceMap.get(selectedWalletId);
            long currentBalance = mappedBalance != null ? mappedBalance : 0L;
            long projectedBalance = FinanceCalculator.calculateProjectedWalletBalance(
                    currentBalance,
                    selectedWalletId,
                    selectedType,
                    result.getParsedAmount(),
                    existingTransaction
            );
            if (projectedBalance < 0L) {
                showNegativeBalanceWarningDialog(transaction, currentBalance, projectedBalance);
                return;
            }
        }

        persistTransaction(transaction);
    }

    private void persistTransaction(Transaction transaction) {
        if (isSaving) {
            return;
        }
        isSaving = true;
        btnSaveTransaction.setEnabled(false);

        boolean success;
        boolean isSettlingNow = isEditMode()
                && transaction.isTrackableDebtOrLoan()
                && transaction.isSettled()
                && existingTransaction != null
                && !existingTransaction.isSettled();
        if (isSettlingNow) {
            transaction.setId(editingId);
            success = databaseHelper.updateAndSettleTransaction(transaction, buildSettlementFor(transaction));
        } else if (isEditMode()) {
            transaction.setId(editingId);
            success = databaseHelper.updateTransaction(transaction);
        } else {
            success = databaseHelper.insertTransaction(transaction) > 0L;
        }

        if (success) {
            Toast.makeText(
                    this,
                    isSettlingNow ? R.string.toast_settlement_success : R.string.toast_transaction_saved,
                    Toast.LENGTH_SHORT
            ).show();
            setResult(RESULT_OK);
            finish();
        } else {
            isSaving = false;
            btnSaveTransaction.setEnabled(true);
            Toast.makeText(this, R.string.toast_transaction_save_failed, Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Đánh dấu "Đã tất toán" trong form phải tạo giao dịch đối ứng giống như tất toán từ Tổng quan.
     */
    private Transaction buildSettlementFor(Transaction transaction) {
        int descriptionRes = TransactionType.DEBT.equals(transaction.getType())
                ? R.string.settlement_desc_repay
                : R.string.settlement_desc_collect;
        return FinanceCalculator.buildSettlementTransaction(
                transaction,
                DateUtils.getTodayIsoDate(),
                getString(descriptionRes, transaction.getDescription())
        );
    }

    private void showNegativeBalanceWarningDialog(
            Transaction transaction,
            long currentBalance,
            long projectedBalance
    ) {
        String walletName = walletNameMap.get(selectedWalletId);
        if (walletName == null) {
            walletName = "";
        }
        String message = getString(
                R.string.dialog_negative_balance_message,
                walletName,
                CurrencyUtils.formatVnd(currentBalance),
                CurrencyUtils.formatVnd(projectedBalance)
        );
        warningDialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_negative_balance_title)
                .setMessage(message)
                .setNegativeButton(R.string.action_review_again, null)
                .setPositiveButton(R.string.action_save_anyway, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        persistTransaction(transaction);
                    }
                })
                .show();
    }

    private void clearErrors() {
        tilAmount.setError(null);
        tilDescription.setError(null);
        tvCategoryError.setVisibility(View.GONE);
        tvDateError.setVisibility(View.GONE);
    }

    private void showValidationError(
            TransactionValidator.ErrorField field,
            TransactionValidator.ErrorCode errorCode
    ) {
        String message = resolveErrorMessage(errorCode);
        switch (field) {
            case DESCRIPTION:
                tilDescription.setError(message);
                etDescription.requestFocus();
                break;
            case AMOUNT:
                tilAmount.setError(message);
                etAmount.requestFocus();
                break;
            case CATEGORY:
                tvCategoryError.setText(message);
                tvCategoryError.setVisibility(View.VISIBLE);
                break;
            case DATE:
                tvDateError.setText(message);
                tvDateError.setVisibility(View.VISIBLE);
                break;
            default:
                Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                break;
        }
    }

    private String resolveErrorMessage(TransactionValidator.ErrorCode errorCode) {
        switch (errorCode) {
            case EMPTY_DESCRIPTION:
                return getString(R.string.error_empty_description);
            case DESCRIPTION_TOO_LONG:
                return getString(R.string.error_description_too_long);
            case EMPTY_AMOUNT:
                return getString(R.string.error_empty_amount);
            case AMOUNT_NOT_POSITIVE:
                return getString(R.string.error_amount_not_positive);
            case AMOUNT_TOO_LARGE:
                return getString(R.string.error_amount_too_large);
            case INVALID_TYPE:
                return getString(R.string.error_invalid_type);
            case EMPTY_CATEGORY:
                return getString(R.string.error_empty_category);
            case INVALID_CATEGORY_FOR_TYPE:
                return getString(R.string.error_invalid_category_for_type);
            case FUTURE_DATE:
                return getString(R.string.error_future_date);
            case INVALID_DATE:
                return getString(R.string.error_invalid_date);
            case INVALID_AMOUNT:
            default:
                return getString(R.string.error_invalid_amount);
        }
    }

    private void showDeleteConfirmation() {
        if (!isEditMode()) {
            return;
        }
        String description = etDescription.getText() != null
                ? etDescription.getText().toString().trim()
                : "";
        String rawAmount = etAmount.getText() != null
                ? etAmount.getText().toString().trim()
                : "";
        String message;
        if (!description.isEmpty()) {
            long parsed = 0L;
            try {
                parsed = Long.parseLong(rawAmount);
            } catch (NumberFormatException ignored) {
                parsed = 0L;
            }
            message = parsed > 0L
                    ? getString(R.string.dialog_delete_message_detail, description, CurrencyUtils.formatVnd(parsed))
                    : getString(R.string.dialog_delete_message);
        } else {
            message = getString(R.string.dialog_delete_message);
        }

        deleteDialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_delete_title)
                .setMessage(message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        boolean deleted = databaseHelper.deleteTransaction(editingId);
                        if (deleted) {
                            Toast.makeText(
                                    AddEditTransactionActivity.this,
                                    R.string.toast_transaction_deleted,
                                    Toast.LENGTH_SHORT
                            ).show();
                            setResult(RESULT_OK);
                            finish();
                        } else {
                            Toast.makeText(
                                    AddEditTransactionActivity.this,
                                    R.string.toast_transaction_delete_failed,
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }
                })
                .show();
    }
}
