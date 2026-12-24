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
import com.example.pocketflow.model.Wallet;
import com.example.pocketflow.model.WalletSummary;
import com.example.pocketflow.model.WalletType;
import com.example.pocketflow.util.CurrencyUtils;

import java.util.ArrayList;

/**
 * Adapter hiển thị danh sách ví cuộn ngang trên màn hình Tổng quan.
 */
public class WalletAdapter extends RecyclerView.Adapter<WalletAdapter.WalletViewHolder> {

    public interface OnWalletClickListener {
        void onWalletClick(WalletSummary walletSummary);
    }

    private final ArrayList<WalletSummary> items = new ArrayList<>();
    private final OnWalletClickListener listener;

    public WalletAdapter(OnWalletClickListener listener) {
        this.listener = listener;
    }

    public void submitList(ArrayList<WalletSummary> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public WalletViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_wallet, parent, false);
        return new WalletViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull WalletViewHolder holder, int position) {
        WalletSummary summary = items.get(position);
        Wallet wallet = summary.getWallet();
        Context context = holder.itemView.getContext();

        WalletType walletType = WalletType.fromCode(wallet.getWalletType());
        String typeLabel = walletType != null
                ? context.getString(walletType.getLabelResId())
                : wallet.getWalletType();

        holder.tvWalletType.setText(typeLabel);
        holder.tvWalletName.setText(wallet.getName());
        holder.tvWalletBalance.setText(CurrencyUtils.formatVnd(summary.getCurrentBalance()));

        int balanceColor = summary.getCurrentBalance() < 0L
                ? ContextCompat.getColor(context, R.color.expense_red)
                : ContextCompat.getColor(context, R.color.primary_green);
        holder.tvWalletBalance.setTextColor(balanceColor);

        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onWalletClick(summary);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class WalletViewHolder extends RecyclerView.ViewHolder {
        final TextView tvWalletType;
        final TextView tvWalletName;
        final TextView tvWalletBalance;

        WalletViewHolder(@NonNull View itemView) {
            super(itemView);
            tvWalletType = itemView.findViewById(R.id.tvWalletType);
            tvWalletName = itemView.findViewById(R.id.tvWalletName);
            tvWalletBalance = itemView.findViewById(R.id.tvWalletBalance);
        }
    }
}
