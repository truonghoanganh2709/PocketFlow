package com.example.pocketflow.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.pocketflow.R;
import com.example.pocketflow.model.Category;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.model.TransactionType;
import com.example.pocketflow.util.CategoryStyleUtils;
import com.example.pocketflow.util.CurrencyUtils;
import com.example.pocketflow.util.DateUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * Adapter hiển thị danh sách giao dịch (Thu, Chi, Đi vay, Cho vay) kèm icon danh mục theo style Stitch.
 */
public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder> {

    public interface OnTransactionActionListener {
        void onTransactionClick(Transaction transaction);

        void onTransactionLongClick(Transaction transaction);
    }

    private final ArrayList<Transaction> transactions = new ArrayList<>();
    private final Map<Long, String> walletNames = new HashMap<>();
    private final OnTransactionActionListener listener;

    public TransactionAdapter(OnTransactionActionListener listener) {
        this.listener = listener;
    }

    public void setWalletNameMap(Map<Long, String> map) {
        walletNames.clear();
        if (map != null) {
            walletNames.putAll(map);
        }
        notifyDataSetChanged();
    }

    public void submitList(ArrayList<Transaction> newItems) {
        transactions.clear();
        if (newItems != null) {
            transactions.addAll(newItems);
        }
        notifyDataSetChanged();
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
        String type = transaction.getType();
        boolean isInflow = TransactionType.isCashInflow(type);

        holder.tvDescription.setText(transaction.getDescription());

        Category category = Category.fromCode(transaction.getCategory());
        String categoryLabel = category != null
                ? context.getString(category.getLabelResId())
                : transaction.getCategory();
        String dateLabel = DateUtils.formatDisplayDate(transaction.getDate());
        String walletName = walletNames.get(transaction.getWalletId());
        String meta;
        if (walletName != null && !walletName.isEmpty()) {
            meta = context.getString(
                    R.string.transaction_meta_with_wallet_format,
                    categoryLabel,
                    walletName,
                    dateLabel
            );
        } else {
            meta = context.getString(R.string.transaction_meta_format, categoryLabel, dateLabel);
        }
        if (transaction.isTrackableDebtOrLoan()) {
            if (transaction.isSettled()) {
                meta = context.getString(
                        R.string.transaction_meta_format,
                        meta,
                        context.getString(R.string.debt_settled_tag)
                );
            } else if (transaction.getDueDate() != null && !transaction.getDueDate().isEmpty()) {
                String dueLabel = context.getString(
                        R.string.debt_due_date_short,
                        DateUtils.formatDisplayDate(transaction.getDueDate())
                );
                meta = context.getString(R.string.transaction_meta_format, meta, dueLabel);
            }
        }
        holder.tvMeta.setText(meta);

        int iconRes = CategoryStyleUtils.getIconRes(transaction.getCategory(), type);
        int accentColor = ContextCompat.getColor(
                context,
                CategoryStyleUtils.getAccentColorRes(transaction.getCategory(), type)
        );
        int softBgColor = ContextCompat.getColor(
                context,
                CategoryStyleUtils.getSoftBgColorRes(transaction.getCategory(), type)
        );
        holder.ivCategoryIcon.setImageResource(iconRes);
        ImageViewCompat.setImageTintList(holder.ivCategoryIcon, ColorStateList.valueOf(accentColor));
        ViewCompat.setBackgroundTintList(holder.iconContainer, ColorStateList.valueOf(softBgColor));

        holder.tvAmount.setText(CurrencyUtils.formatSignedVnd(transaction.getAmount(), isInflow));
        if (Category.COLLECT_DEBT.getCode().equals(transaction.getCategory())) {
            holder.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.primary_green));
        } else if (Category.REPAY_DEBT.getCode().equals(transaction.getCategory())) {
            holder.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.debt_amber));
        } else if (TransactionType.INCOME.equals(type)) {
            holder.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.primary_green));
        } else if (TransactionType.DEBT.equals(type)) {
            holder.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.debt_amber));
        } else if (TransactionType.LOAN.equals(type)) {
            holder.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.loan_indigo));
        } else {
            holder.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.expense_red));
        }

        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onTransactionClick(transaction);
                }
            }
        });

        holder.itemView.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                if (listener != null) {
                    listener.onTransactionLongClick(transaction);
                    return true;
                }
                return false;
            }
        });
    }

    @Override
    public int getItemCount() {
        return transactions.size();
    }

    static final class TransactionViewHolder extends RecyclerView.ViewHolder {
        final FrameLayout iconContainer;
        final ImageView ivCategoryIcon;
        final TextView tvDescription;
        final TextView tvMeta;
        final TextView tvAmount;

        TransactionViewHolder(@NonNull View itemView) {
            super(itemView);
            iconContainer = itemView.findViewById(R.id.iconContainer);
            ivCategoryIcon = itemView.findViewById(R.id.ivCategoryIcon);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvMeta = itemView.findViewById(R.id.tvMeta);
            tvAmount = itemView.findViewById(R.id.tvAmount);
        }
    }
}
