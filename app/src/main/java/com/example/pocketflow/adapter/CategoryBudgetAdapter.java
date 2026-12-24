package com.example.pocketflow.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.pocketflow.R;
import com.example.pocketflow.model.Category;
import com.example.pocketflow.model.CategoryBudgetStatus;
import com.example.pocketflow.model.TransactionType;
import com.example.pocketflow.util.CategoryStyleUtils;
import com.example.pocketflow.util.CurrencyUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;

/**
 * Adapter hiển thị danh sách ngân sách và mức chi tiêu của từng danh mục theo style Stitch.
 */
public class CategoryBudgetAdapter extends RecyclerView.Adapter<CategoryBudgetAdapter.BudgetViewHolder> {

    public interface OnCategoryBudgetClickListener {
        void onEditCategoryBudget(CategoryBudgetStatus status);
    }

    private final ArrayList<CategoryBudgetStatus> items = new ArrayList<>();
    private final OnCategoryBudgetClickListener listener;
    private boolean editable = true;

    public CategoryBudgetAdapter(OnCategoryBudgetClickListener listener) {
        this.listener = listener;
    }

    public void setEditable(boolean editable) {
        if (this.editable != editable) {
            this.editable = editable;
            notifyDataSetChanged();
        }
    }

    public void submitList(ArrayList<CategoryBudgetStatus> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BudgetViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category_budget, parent, false);
        return new BudgetViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BudgetViewHolder holder, int position) {
        CategoryBudgetStatus status = items.get(position);
        Context context = holder.itemView.getContext();

        Category category = Category.fromCode(status.getCategoryCode());
        String name = category != null
                ? context.getString(category.getLabelResId())
                : status.getCategoryCode();
        holder.tvCatBudgetName.setText(name);

        int iconRes = CategoryStyleUtils.getIconRes(status.getCategoryCode(), TransactionType.EXPENSE);
        int accentColor = ContextCompat.getColor(
                context,
                CategoryStyleUtils.getAccentColorRes(status.getCategoryCode(), TransactionType.EXPENSE)
        );
        int softBgColor = ContextCompat.getColor(
                context,
                CategoryStyleUtils.getSoftBgColorRes(status.getCategoryCode(), TransactionType.EXPENSE)
        );
        holder.ivCatBudgetIcon.setImageResource(iconRes);
        ImageViewCompat.setImageTintList(holder.ivCatBudgetIcon, ColorStateList.valueOf(accentColor));
        ViewCompat.setBackgroundTintList(holder.iconCatBudgetContainer, ColorStateList.valueOf(softBgColor));

        if (!status.isBudgetSet()) {
            holder.cardCategoryBudget.setStrokeColor(ContextCompat.getColor(context, R.color.border_subtle));
            holder.btnSetCategoryBudget.setVisibility(View.VISIBLE);
            holder.btnSetCategoryBudget.setText(R.string.budget_category_set_btn);
            holder.tvCatBudgetPercent.setVisibility(View.GONE);
            holder.tvCatBudgetOverBadge.setVisibility(View.GONE);
            holder.tvCatBudgetRatio.setVisibility(View.GONE);
            holder.layoutCatBudgetConfigured.setVisibility(View.GONE);
            holder.tvCatBudgetUnsetState.setVisibility(View.VISIBLE);
            String spentOnly = context.getString(
                    R.string.budget_category_spent_only,
                    CurrencyUtils.formatVnd(status.getSpentAmount())
            );
            String unsetText = context.getString(R.string.budget_category_unset);
            holder.tvCatBudgetUnsetState.setText(
                    context.getString(R.string.transaction_meta_format, spentOnly, unsetText)
            );
        } else {
            holder.btnSetCategoryBudget.setVisibility(View.GONE);
            holder.tvCatBudgetUnsetState.setVisibility(View.GONE);
            holder.tvCatBudgetRatio.setVisibility(View.VISIBLE);
            holder.layoutCatBudgetConfigured.setVisibility(View.VISIBLE);
            holder.tvCatBudgetPercent.setVisibility(View.VISIBLE);

            holder.tvCatBudgetRatio.setText(context.getString(
                    R.string.budget_category_ratio_format,
                    CurrencyUtils.formatVnd(status.getSpentAmount()),
                    CurrencyUtils.formatVnd(status.getBudgetAmount())
            ));
            holder.tvCatBudgetRemaining.setText(context.getString(
                    R.string.budget_category_remaining_format,
                    CurrencyUtils.formatVnd(status.getRemainingAmount())
            ));

            int rawPercent = status.getUsagePercent();
            holder.tvCatBudgetPercent.setText(context.getString(R.string.dashboard_category_percent, rawPercent));
            int clamped = Math.min(100, Math.max(0, rawPercent));
            holder.progressCatBudget.setProgress(clamped);

            if (status.isOverBudget()) {
                int red = ContextCompat.getColor(context, R.color.expense_red);
                holder.cardCategoryBudget.setStrokeColor(ContextCompat.getColor(context, R.color.expense_stroke_alert));
                holder.tvCatBudgetOverBadge.setVisibility(View.GONE);
                holder.tvCatBudgetPercent.setTextColor(red);
                holder.tvCatBudgetRemaining.setTextColor(red);
                holder.progressCatBudget.setProgressTintList(ColorStateList.valueOf(red));
            } else {
                holder.cardCategoryBudget.setStrokeColor(ContextCompat.getColor(context, R.color.border_subtle));
                holder.tvCatBudgetOverBadge.setVisibility(View.GONE);
                holder.tvCatBudgetPercent.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
                holder.tvCatBudgetRemaining.setTextColor(ContextCompat.getColor(context, R.color.text_muted));
                holder.progressCatBudget.setProgressTintList(ColorStateList.valueOf(accentColor));
            }
        }

        holder.btnSetCategoryBudget.setEnabled(editable);
        holder.btnSetCategoryBudget.setAlpha(editable ? 1.0f : 0.4f);
        holder.itemView.setClickable(editable);

        View.OnClickListener clickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (editable && listener != null) {
                    listener.onEditCategoryBudget(status);
                }
            }
        };
        holder.itemView.setOnClickListener(clickListener);
        holder.btnSetCategoryBudget.setOnClickListener(clickListener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class BudgetViewHolder extends RecyclerView.ViewHolder {
        final MaterialCardView cardCategoryBudget;
        final FrameLayout iconCatBudgetContainer;
        final ImageView ivCatBudgetIcon;
        final TextView tvCatBudgetName;
        final TextView tvCatBudgetPercent;
        final TextView tvCatBudgetOverBadge;
        final MaterialButton btnSetCategoryBudget;
        final TextView tvCatBudgetUnsetState;
        final TextView tvCatBudgetRatio;
        final LinearLayout layoutCatBudgetConfigured;
        final TextView tvCatBudgetRemaining;
        final ProgressBar progressCatBudget;

        BudgetViewHolder(@NonNull View itemView) {
            super(itemView);
            cardCategoryBudget = itemView.findViewById(R.id.cardCategoryBudget);
            iconCatBudgetContainer = itemView.findViewById(R.id.iconCatBudgetContainer);
            ivCatBudgetIcon = itemView.findViewById(R.id.ivCatBudgetIcon);
            tvCatBudgetName = itemView.findViewById(R.id.tvCatBudgetName);
            tvCatBudgetPercent = itemView.findViewById(R.id.tvCatBudgetPercent);
            tvCatBudgetOverBadge = itemView.findViewById(R.id.tvCatBudgetOverBadge);
            btnSetCategoryBudget = itemView.findViewById(R.id.btnSetCategoryBudget);
            tvCatBudgetUnsetState = itemView.findViewById(R.id.tvCatBudgetUnsetState);
            tvCatBudgetRatio = itemView.findViewById(R.id.tvCatBudgetRatio);
            layoutCatBudgetConfigured = itemView.findViewById(R.id.layoutCatBudgetConfigured);
            tvCatBudgetRemaining = itemView.findViewById(R.id.tvCatBudgetRemaining);
            progressCatBudget = itemView.findViewById(R.id.progressCatBudget);
        }
    }
}
