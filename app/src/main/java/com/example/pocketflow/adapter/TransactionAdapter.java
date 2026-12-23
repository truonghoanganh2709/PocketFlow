package com.example.pocketflow.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.example.pocketflow.R;
import com.example.pocketflow.model.Transaction;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Locale;

/** RecyclerView adapter rendering localized transaction rows for history lists. */
public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder> {
    public interface OnTransactionClickListener {
        void onTransactionClick(Transaction transaction);
    }

    private static final String[] INCOME_KEYS = {"Salary", "Bonus", "Investment", "Other income"};
    private static final String[] EXPENSE_KEYS = {
            "Food", "Transportation", "Shopping", "Entertainment",
            "Bills", "Healthcare", "Education", "Other expenses"
    };

    private final ArrayList<Transaction> transactions = new ArrayList<>();
    private final OnTransactionClickListener clickListener;
    private final NumberFormat moneyFormat;

    public TransactionAdapter(OnTransactionClickListener clickListener) {
        this.clickListener = clickListener;
        this.moneyFormat = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
        this.moneyFormat.setMaximumFractionDigits(0);
    }

    public void submitTransactions(ArrayList<Transaction> items) {
        transactions.clear();
        if (items != null) {
            transactions.addAll(items);
        }
        notifyDataSetChanged();
    }

    public Transaction getTransactionAt(int position) {
        return transactions.get(position);
    }

    @NonNull
    @Override
    public TransactionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_transaction, parent, false);
        return new TransactionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TransactionViewHolder holder, int position) {
        Transaction transaction = transactions.get(position);
        Context context = holder.itemView.getContext();
        boolean isIncome = "INCOME".equals(transaction.getType());

        holder.description.setText(transaction.getDescription());
        holder.typeCategory.setText(context.getString(
                R.string.transaction_type_category,
                context.getString(isIncome ? R.string.income : R.string.expense),
                localizedCategory(context, transaction.getCategory())
        ));
        holder.date.setText(transaction.getDate());
        holder.amount.setText((isIncome ? "+ " : "\u2212 ") + moneyFormat.format(transaction.getAmount()));
        holder.amount.setTextColor(ContextCompat.getColor(
                context, isIncome ? R.color.emerald : R.color.navy));

        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onTransactionClick(transaction);
            }
        });
    }

    @Override
    public int getItemCount() {
        return transactions.size();
    }

    private String localizedCategory(Context context, String category) {
        for (int i = 0; i < INCOME_KEYS.length; i++) {
            if (INCOME_KEYS[i].equals(category)) {
                return context.getResources().getStringArray(R.array.income_categories)[i];
            }
        }
        for (int i = 0; i < EXPENSE_KEYS.length; i++) {
            if (EXPENSE_KEYS[i].equals(category)) {
                return context.getResources().getStringArray(R.array.expense_categories)[i];
            }
        }
        return context.getString(R.string.category_other);
    }

    static final class TransactionViewHolder extends RecyclerView.ViewHolder {
        final TextView description;
        final TextView typeCategory;
        final TextView date;
        final TextView amount;

        TransactionViewHolder(@NonNull View itemView) {
            super(itemView);
            description = itemView.findViewById(R.id.transactionDescription);
            typeCategory = itemView.findViewById(R.id.transactionTypeCategory);
            date = itemView.findViewById(R.id.transactionDate);
            amount = itemView.findViewById(R.id.transactionAmount);
        }
    }
}
