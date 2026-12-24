package com.example.pocketflow.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.pocketflow.R;
import com.example.pocketflow.model.CategorySummary;
import com.example.pocketflow.model.TransactionType;
import com.example.pocketflow.util.CategoryStyleUtils;
import com.example.pocketflow.util.CurrencyUtils;

import java.util.ArrayList;

/**
 * Biểu đồ vòng (Donut Chart) hiển thị tỷ lệ chi tiêu theo danh mục theo phong cách Stitch.
 */
public class ExpenseDonutChartView extends View {

    private final ArrayList<CategorySummary> items = new ArrayList<>();
    private long totalExpense = 0L;

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint totalTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();

    private float strokeWidth;

    public ExpenseDonutChartView(Context context) {
        super(context);
        init(context);
    }

    public ExpenseDonutChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public ExpenseDonutChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        strokeWidth = dpToPx(14f);

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(strokeWidth);
        trackPaint.setColor(ContextCompat.getColor(context, R.color.border_subtle));

        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeWidth(strokeWidth);
        arcPaint.setStrokeCap(Paint.Cap.BUTT);

        totalTextPaint.setColor(ContextCompat.getColor(context, R.color.text_primary));
        totalTextPaint.setTextSize(spToPx(13f));
        totalTextPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        totalTextPaint.setTextAlign(Paint.Align.CENTER);

        labelTextPaint.setColor(ContextCompat.getColor(context, R.color.text_muted));
        labelTextPaint.setTextSize(spToPx(11f));
        labelTextPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setData(ArrayList<CategorySummary> summaries, long totalExpense) {
        items.clear();
        if (summaries != null) {
            items.addAll(summaries);
        }
        this.totalExpense = Math.max(0L, totalExpense);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();
        float size = Math.min(width, height);
        float halfStroke = strokeWidth / 2f;
        float pad = dpToPx(2f) + halfStroke;
        float left = (width - size) / 2f + pad;
        float top = (height - size) / 2f + pad;
        float right = left + size - pad * 2f;
        float bottom = top + size - pad * 2f;

        if (right <= left || bottom <= top) {
            return;
        }
        oval.set(left, top, right, bottom);

        canvas.drawArc(oval, 0f, 360f, false, trackPaint);

        if (totalExpense > 0L && !items.isEmpty()) {
            float startAngle = -90f;
            float sum = 0f;
            for (CategorySummary summary : items) {
                if (summary.getTotalAmount() > 0L) {
                    sum += summary.getTotalAmount();
                }
            }
            if (sum > 0f) {
                for (int i = 0; i < items.size(); i++) {
                    CategorySummary summary = items.get(i);
                    if (summary.getTotalAmount() <= 0L) {
                        continue;
                    }
                    float sweep = (summary.getTotalAmount() / sum) * 360f;
                    int colorRes = CategoryStyleUtils.getAccentColorRes(
                            summary.getCategoryCode(),
                            TransactionType.EXPENSE
                    );
                    arcPaint.setColor(ContextCompat.getColor(getContext(), colorRes));
                    canvas.drawArc(oval, startAngle, sweep, false, arcPaint);
                    startAngle += sweep;
                }
            }
        }

        float cx = oval.centerX();
        float cy = oval.centerY();
        String totalLabel = totalExpense > 0L ? CurrencyUtils.formatCompactVnd(totalExpense) : "0";
        String subLabel = getContext().getString(R.string.dashboard_expense_overview_center);

        Paint.FontMetrics totalFm = totalTextPaint.getFontMetrics();
        Paint.FontMetrics subFm = labelTextPaint.getFontMetrics();
        float totalHeight = totalFm.descent - totalFm.ascent;
        float subHeight = subFm.descent - subFm.ascent;
        float gap = dpToPx(2f);
        float blockTop = cy - (totalHeight + gap + subHeight) / 2f;

        canvas.drawText(totalLabel, cx, blockTop - totalFm.ascent, totalTextPaint);
        canvas.drawText(subLabel, cx, blockTop + totalHeight + gap - subFm.ascent, labelTextPaint);
    }

    private float dpToPx(float dp) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics()
        );
    }

    private float spToPx(float sp) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, sp, getResources().getDisplayMetrics()
        );
    }
}
