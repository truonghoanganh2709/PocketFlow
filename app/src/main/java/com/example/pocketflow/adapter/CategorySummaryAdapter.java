package com.example.pocketflow.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.pocketflow.R;
import com.example.pocketflow.model.Category;
import com.example.pocketflow.model.CategorySummary;
import com.example.pocketflow.model.TransactionType;
import com.example.pocketflow.util.CategoryStyleUtils;
import com.example.pocketflow.util.CurrencyUtils;

import java.util.ArrayList;

/**
 * Adapter hiển thị thống kê chi tiêu theo từng danh mục với màu sắc Stitch.
 */
public class CategorySummaryAdapter extends RecyclerView.Adapter<CategorySummaryAdapter.SummaryViewHolder> {

    private final ArrayList<CategorySummary> items = new ArrayList<>();

    public void submitList(ArrayList<CategorySummary> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public SummaryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category_summary, parent, false);
        return new SummaryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SummaryViewHolder holder, int position) {
        CategorySummary summary = items.get(position);
        Context context = holder.itemView.getContext();

        Category category = Category.fromCode(summary.getCategoryCode());
        String label = category != null
                ? context.getString(category.getLabelResId())
                : summary.getCategoryCode();

        int accentColor = ContextCompat.getColor(
                context,
                CategoryStyleUtils.getAccentColorRes(summary.getCategoryCode(), TransactionType.EXPENSE)
        );
        ViewCompat.setBackgroundTintList(holder.viewCategoryDot, ColorStateList.valueOf(accentColor));
        holder.progressCategory.setProgressTintList(ColorStateList.valueOf(accentColor));

        holder.tvCategoryName.setText(label);
        holder.tvCategoryAmount.setText(CurrencyUtils.formatVnd(summary.getTotalAmount()));
        holder.tvCategoryPercent.setText(
                context.getString(R.string.dashboard_category_percent, summary.getPercentage())
        );
        holder.progressCategory.setProgress(Math.min(100, Math.max(0, summary.getPercentage())));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class SummaryViewHolder extends RecyclerView.ViewHolder {
        final View viewCategoryDot;
        final TextView tvCategoryName;
        final TextView tvCategoryAmount;
        final TextView tvCategoryPercent;
        final ProgressBar progressCategory;

        SummaryViewHolder(@NonNull View itemView) {
            super(itemView);
            viewCategoryDot = itemView.findViewById(R.id.viewCategoryDot);
            tvCategoryName = itemView.findViewById(R.id.tvCategoryName);
            tvCategoryAmount = itemView.findViewById(R.id.tvCategoryAmount);
            tvCategoryPercent = itemView.findViewById(R.id.tvCategoryPercent);
            progressCategory = itemView.findViewById(R.id.progressCategory);
        }
    }
}
