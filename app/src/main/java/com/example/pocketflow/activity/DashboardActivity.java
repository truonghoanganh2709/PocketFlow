package com.example.pocketflow.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import com.example.pocketflow.R;
import com.example.pocketflow.database.TransactionDatabaseHelper;
import com.example.pocketflow.model.Transaction;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Locale;

public class DashboardActivity extends AppCompatActivity {
    private TransactionDatabaseHelper database;
    private LinearLayout list;
    private TextView empty;
    private ActivityResultLauncher<Intent> transactionEditor;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state); setContentView(R.layout.activity_dashboard);
        database = new TransactionDatabaseHelper(this);
        list = findViewById(R.id.transactionList); empty = findViewById(R.id.emptyText);
        transactionEditor = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == RESULT_OK) renderTransactions();
        });
        findViewById(R.id.addButton).setOnClickListener(v -> transactionEditor.launch(new Intent(this, AddEditTransactionActivity.class)));
    }
    @Override protected void onResume() { super.onResume(); renderTransactions(); }
    private void renderTransactions() {
        list.removeAllViews(); ArrayList<Transaction> transactions;
        try { transactions = database.getAll(); }
        catch (RuntimeException e) {
            transactions = new ArrayList<>();
            empty.setText(R.string.storage_error);
            empty.setVisibility(View.VISIBLE); list.setVisibility(View.GONE);
            return;
        }
        empty.setText(R.string.transactions_empty);
        boolean hasItems = !transactions.isEmpty(); empty.setVisibility(hasItems ? View.GONE : View.VISIBLE); list.setVisibility(hasItems ? View.VISIBLE : View.GONE);
        for (Transaction t : transactions) {
            LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setPadding(dp(16), dp(14), dp(16), dp(14));
            card.setBackground(ContextCompat.getDrawable(this, R.drawable.bg_transaction_card));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2); params.bottomMargin = dp(10); card.setLayoutParams(params);
            TextView title = new TextView(this); title.setText(t.getDescription()); title.setTextColor(getColor(R.color.navy)); title.setTextSize(17); title.setTypeface(null, 1);
            TextView detail = new TextView(this); detail.setText(t.getCategory() + " · " + t.getDate()); detail.setTextColor(getColor(R.color.muted)); detail.setTextSize(13); detail.setPadding(0, dp(5), 0, dp(8));
            TextView value = new TextView(this); NumberFormat format = NumberFormat.getCurrencyInstance(new Locale("vi", "VN")); format.setMaximumFractionDigits(0);
            value.setText(("INCOME".equals(t.getType()) ? "+ " : "− ") + format.format(t.getAmount())); value.setTextColor(getColor("INCOME".equals(t.getType()) ? R.color.emerald : R.color.navy)); value.setTextSize(16); value.setTypeface(null, 1);
            card.addView(title); card.addView(detail); card.addView(value); card.setOnClickListener(v -> transactionEditor.launch(new Intent(this, AddEditTransactionActivity.class).putExtra(AddEditTransactionActivity.EXTRA_TRANSACTION_ID, t.getId()))); list.addView(card);
        }
    }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    @Override protected void onDestroy() { database.close(); super.onDestroy(); }
}
