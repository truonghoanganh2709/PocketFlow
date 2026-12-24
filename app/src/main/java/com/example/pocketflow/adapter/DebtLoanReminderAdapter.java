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
import com.example.pocketflow.model.TransactionType;
import com.example.pocketflow.util.CurrencyUtils;
import com.example.pocketflow.util.DateUtils;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * Adapter hiển thị danh sách khoản Đi vay / Cho vay chưa tất toán và nút tất toán 1 chạm trên Dashboard.
 */
public class DebtLoanReminderAdapter extends RecyclerView.Adapter<DebtLoanReminderAdapter.ReminderViewHolder> {

    public interface OnReminderActionListener {
        void onReminderClick(Transaction transaction);

        void onSettleClick(Transaction transaction);
    }

    private final ArrayList<Transaction> items = new ArrayList<>();
    private final Map<Long, String> walletNames = new HashMap<>();
    private final OnReminderActionListener listener;
    private String todayIsoDate = DateUtils.getTodayIsoDate();

    public DebtLoanReminderAdapter(OnReminderActionListener listener) {
        this.listener = listener;
    }

    public void setWalletNameMap(Map<Long, String> map) {
        walletNames.clear();
        if (map != null) {
            walletNames.putAll(map);
        }
        notifyDataSetChanged();
    }

    public void submitList(ArrayList<Transaction> newItems, String todayIsoDate) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        if (todayIsoDate != null && !todayIsoDate.isEmpty()) {
            this.todayIsoDate = todayIsoDate;
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ReminderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_debt_loan_reminder, parent, false);
        return new ReminderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReminderViewHolder holder, int position) {
        Transaction tx = items.get(position);
        Context context = holder.itemView.getContext();
        boolean isDebt = TransactionType.DEBT.equals(tx.getType());

        holder.tvReminderDesc.setText(tx.getDescription());
        holder.tvReminderAmount.setText(CurrencyUtils.formatVnd(tx.getAmount()));

        if (isDebt) {
            int amber = ContextCompat.getColor(context, R.color.debt_amber);
            holder.tvReminderTypeBadge.setText(R.string.badge_debt);
            holder.tvReminderTypeBadge.setBackgroundResource(R.drawable.bg_badge_debt);
            holder.tvReminderTypeBadge.setTextColor(amber);
            holder.tvReminderAmount.setTextColor(amber);
            holder.btnSettleReminder.setText(R.string.action_settle_debt);
        } else {
            int indigo = ContextCompat.getColor(context, R.color.loan_indigo);
            holder.tvReminderTypeBadge.setText(R.string.badge_loan);
            holder.tvReminderTypeBadge.setBackgroundResource(R.drawable.bg_badge_loan);
            holder.tvReminderTypeBadge.setTextColor(indigo);
            holder.tvReminderAmount.setTextColor(indigo);
            holder.btnSettleReminder.setText(R.string.action_settle_loan);
        }

        String dueDate = tx.getDueDate();
        String walletName = walletNames.get(tx.getWalletId());
        if (walletName == null) {
            walletName = "";
        }

        if (dueDate != null && DateUtils.parseIsoDateParts(dueDate) != null) {
            int daysDiff = DateUtils.daysBetweenIsoDates(todayIsoDate, dueDate);
            if (daysDiff < 0) {
                holder.tvReminderUrgency.setText(context.getString(R.string.reminder_overdue_days, Math.abs(daysDiff)));
                holder.tvReminderUrgency.setTextColor(ContextCompat.getColor(context, R.color.error_light));
            } else if (daysDiff == 0) {
                holder.tvReminderUrgency.setText(R.string.reminder_due_today);
                holder.tvReminderUrgency.setTextColor(ContextCompat.getColor(context, R.color.error_light));
            } else if (daysDiff <= 3) {
                holder.tvReminderUrgency.setText(context.getString(R.string.reminder_due_in_days, daysDiff));
                holder.tvReminderUrgency.setTextColor(ContextCompat.getColor(context, R.color.warning_amber));
            } else {
                holder.tvReminderUrgency.setText(context.getString(R.string.reminder_due_in_days, daysDiff));
                holder.tvReminderUrgency.setTextColor(ContextCompat.getColor(context, R.color.text_muted));
            }
            String dueLabel = context.getString(R.string.debt_due_date_short, DateUtils.formatDisplayDate(dueDate));
            holder.tvReminderMeta.setText(walletName.isEmpty()
                    ? dueLabel
                    : context.getString(R.string.transaction_meta_format, walletName, dueLabel));
        } else {
            holder.tvReminderUrgency.setText(R.string.reminder_no_due_date);
            holder.tvReminderUrgency.setTextColor(ContextCompat.getColor(context, R.color.text_muted));
            String dateLabel = DateUtils.formatDisplayDate(tx.getDate());
            holder.tvReminderMeta.setText(walletName.isEmpty()
                    ? dateLabel
                    : context.getString(R.string.transaction_meta_format, walletName, dateLabel));
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onReminderClick(tx);
            }
        });
        holder.btnSettleReminder.setOnClickListener(v -> {
            if (listener != null) {
                listener.onSettleClick(tx);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class ReminderViewHolder extends RecyclerView.ViewHolder {
        final TextView tvReminderTypeBadge;
        final TextView tvReminderDesc;
        final TextView tvReminderAmount;
        final TextView tvReminderUrgency;
        final TextView tvReminderMeta;
        final MaterialButton btnSettleReminder;

        ReminderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvReminderTypeBadge = itemView.findViewById(R.id.tvReminderTypeBadge);
            tvReminderDesc = itemView.findViewById(R.id.tvReminderDesc);
            tvReminderAmount = itemView.findViewById(R.id.tvReminderAmount);
            tvReminderUrgency = itemView.findViewById(R.id.tvReminderUrgency);
            tvReminderMeta = itemView.findViewById(R.id.tvReminderMeta);
            btnSettleReminder = itemView.findViewById(R.id.btnSettleReminder);
        }
    }
}
