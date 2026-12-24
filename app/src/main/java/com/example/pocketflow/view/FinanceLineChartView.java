package com.example.pocketflow.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import com.example.pocketflow.model.DailyPoint;
import com.example.pocketflow.util.CurrencyUtils;

import java.util.ArrayList;

/**
 * Biểu đồ đường thuần Canvas hiển thị dữ liệu thu hoặc chi theo từng ngày trong tháng.
 */
public class FinanceLineChartView extends View {

    public interface OnPointSelectedListener {
        void onPointSelected(DailyPoint point);
    }

    private final ArrayList<DailyPoint> points = new ArrayList<>();
    private OnPointSelectedListener pointSelectedListener;

    private int lineColor = Color.parseColor("#FF22C55E");
    private int fillTopColor = Color.parseColor("#4422C55E");
    private int fillBottomColor = Color.parseColor("#0022C55E");
    private String emptyMessage = "";
    private int selectedIndex = -1;

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint guidePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint emptyBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint emptyTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path linePath = new Path();
    private final Path fillPath = new Path();
    private final RectF chartRect = new RectF();

    private float paddingLeft;
    private float paddingRight;
    private float paddingTop;
    private float paddingBottom;
    private float dotRadius;
    private float selectedDotRadius;

    public FinanceLineChartView(Context context) {
        super(context);
        init();
    }

    public FinanceLineChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public FinanceLineChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        paddingLeft = dpToPx(52f);
        paddingRight = dpToPx(12f);
        paddingTop = dpToPx(16f);
        paddingBottom = dpToPx(28f);
        dotRadius = dpToPx(3.5f);
        selectedDotRadius = dpToPx(6f);

        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(dpToPx(2.5f));
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setColor(lineColor);

        fillPaint.setStyle(Paint.Style.FILL);

        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(dpToPx(1f));
        gridPaint.setColor(Color.parseColor("#FF272C33"));
        gridPaint.setPathEffect(new DashPathEffect(new float[]{dpToPx(4f), dpToPx(4f)}, 0f));

        guidePaint.setStyle(Paint.Style.STROKE);
        guidePaint.setStrokeWidth(dpToPx(1.2f));
        guidePaint.setColor(Color.parseColor("#FF6B7280"));
        guidePaint.setPathEffect(new DashPathEffect(new float[]{dpToPx(3f), dpToPx(3f)}, 0f));

        axisTextPaint.setColor(Color.parseColor("#FF9CA3AF"));
        axisTextPaint.setTextSize(spToPx(11f));

        dotFillPaint.setStyle(Paint.Style.FILL);
        dotFillPaint.setColor(Color.parseColor("#FF14171A"));

        dotStrokePaint.setStyle(Paint.Style.STROKE);
        dotStrokePaint.setStrokeWidth(dpToPx(2f));
        dotStrokePaint.setColor(lineColor);

        emptyBorderPaint.setStyle(Paint.Style.STROKE);
        emptyBorderPaint.setStrokeWidth(dpToPx(1.2f));
        emptyBorderPaint.setColor(Color.parseColor("#FF272C33"));
        emptyBorderPaint.setPathEffect(new DashPathEffect(new float[]{dpToPx(6f), dpToPx(4f)}, 0f));

        emptyTextPaint.setColor(Color.parseColor("#FF9CA3AF"));
        emptyTextPaint.setTextSize(spToPx(13f));
        emptyTextPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setChartStyle(int lineColor, int fillTopColor, int fillBottomColor, String emptyMessage) {
        this.lineColor = lineColor;
        this.fillTopColor = fillTopColor;
        this.fillBottomColor = fillBottomColor;
        this.emptyMessage = emptyMessage != null ? emptyMessage : "";
        linePaint.setColor(lineColor);
        dotStrokePaint.setColor(lineColor);
        invalidate();
    }

    public void setData(ArrayList<DailyPoint> newPoints) {
        points.clear();
        if (newPoints != null) {
            points.addAll(newPoints);
        }
        selectedIndex = -1;
        invalidate();
    }

    public void setOnPointSelectedListener(OnPointSelectedListener listener) {
        this.pointSelectedListener = listener;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        long maxRaw = 0L;
        for (DailyPoint point : points) {
            if (point.getTotalAmount() > maxRaw) {
                maxRaw = point.getTotalAmount();
            }
        }

        if (points.isEmpty() || maxRaw == 0L) {
            drawEmptyState(canvas);
            return;
        }

        float left = paddingLeft;
        float right = getWidth() - paddingRight;
        float top = paddingTop;
        float bottom = getHeight() - paddingBottom;
        if (right <= left || bottom <= top) {
            return;
        }
        chartRect.set(left, top, right, bottom);

        long niceMax = computeNiceCeiling(maxRaw);
        drawGridAndYAxis(canvas, niceMax);
        drawXAxisTicks(canvas);

        int count = points.size();
        float xStep = count > 1 ? chartRect.width() / (count - 1) : 0f;

        linePath.reset();
        fillPath.reset();

        for (int i = 0; i < count; i++) {
            float x = chartRect.left + i * xStep;
            float ratio = (float) points.get(i).getTotalAmount() / (float) niceMax;
            float y = chartRect.bottom - ratio * chartRect.height();

            if (i == 0) {
                linePath.moveTo(x, y);
                fillPath.moveTo(x, chartRect.bottom);
                fillPath.lineTo(x, y);
            } else {
                linePath.lineTo(x, y);
                fillPath.lineTo(x, y);
            }
        }

        float lastX = chartRect.left + (count - 1) * xStep;
        fillPath.lineTo(lastX, chartRect.bottom);
        fillPath.close();

        LinearGradient gradient = new LinearGradient(
                0f, chartRect.top,
                0f, chartRect.bottom,
                fillTopColor,
                fillBottomColor,
                Shader.TileMode.CLAMP
        );
        fillPaint.setShader(gradient);
        canvas.drawPath(fillPath, fillPaint);
        canvas.drawPath(linePath, linePaint);

        if (selectedIndex >= 0 && selectedIndex < count) {
            float selX = chartRect.left + selectedIndex * xStep;
            canvas.drawLine(selX, chartRect.top, selX, chartRect.bottom, guidePaint);
        }

        for (int i = 0; i < count; i++) {
            DailyPoint point = points.get(i);
            if (point.getTotalAmount() > 0L || i == selectedIndex) {
                float x = chartRect.left + i * xStep;
                float ratio = (float) point.getTotalAmount() / (float) niceMax;
                float y = chartRect.bottom - ratio * chartRect.height();
                boolean isSelected = i == selectedIndex;
                float radius = isSelected ? selectedDotRadius : dotRadius;

                if (isSelected) {
                    dotFillPaint.setColor(lineColor);
                    canvas.drawCircle(x, y, radius, dotFillPaint);
                    dotFillPaint.setColor(Color.parseColor("#FF14171A"));
                    canvas.drawCircle(x, y, radius * 0.45f, dotFillPaint);
                } else {
                    dotFillPaint.setColor(Color.parseColor("#FF14171A"));
                    canvas.drawCircle(x, y, radius, dotFillPaint);
                    canvas.drawCircle(x, y, radius, dotStrokePaint);
                }
            }
        }
    }

    private void drawEmptyState(Canvas canvas) {
        float inset = dpToPx(8f);
        RectF box = new RectF(inset, inset, getWidth() - inset, getHeight() - inset);
        float corner = dpToPx(12f);
        canvas.drawRoundRect(box, corner, corner, emptyBorderPaint);

        if (!emptyMessage.isEmpty()) {
            Paint.FontMetrics fm = emptyTextPaint.getFontMetrics();
            float textY = box.centerY() - (fm.ascent + fm.descent) / 2f;
            canvas.drawText(emptyMessage, box.centerX(), textY, emptyTextPaint);
        }
    }

    private void drawGridAndYAxis(Canvas canvas, long niceMax) {
        axisTextPaint.setTextAlign(Paint.Align.RIGHT);
        Paint.FontMetrics fm = axisTextPaint.getFontMetrics();
        float textOffset = (fm.ascent + fm.descent) / 2f;
        int steps = 3;

        for (int i = 0; i <= steps; i++) {
            long value = (niceMax * i) / steps;
            float y = chartRect.bottom - (chartRect.height() * i) / steps;
            canvas.drawLine(chartRect.left, y, chartRect.right, y, gridPaint);
            String label = CurrencyUtils.formatCompactVnd(value);
            canvas.drawText(label, chartRect.left - dpToPx(8f), y - textOffset, axisTextPaint);
        }
    }

    private void drawXAxisTicks(Canvas canvas) {
        int count = points.size();
        if (count == 0) {
            return;
        }
        axisTextPaint.setTextAlign(Paint.Align.CENTER);
        float y = getHeight() - dpToPx(8f);
        float xStep = count > 1 ? chartRect.width() / (count - 1) : 0f;

        for (int i = 0; i < count; i++) {
            int day = points.get(i).getDayOfMonth();
            boolean showLabel = day == 1 || day == count || (day % 5 == 0 && (count - day) >= 3);
            if (showLabel) {
                float x = chartRect.left + i * xStep;
                canvas.drawText(String.valueOf(day), x, y, axisTextPaint);
            }
        }
    }

    private long computeNiceCeiling(long maxRaw) {
        if (maxRaw <= 0L) {
            return 100_000L;
        }
        double magnitude = Math.pow(10, Math.floor(Math.log10(maxRaw)));
        double normalized = maxRaw / magnitude;
        double niceNormalized;
        if (normalized <= 1.0) {
            niceNormalized = 1.0;
        } else if (normalized <= 1.5) {
            niceNormalized = 1.5;
        } else if (normalized <= 2.0) {
            niceNormalized = 2.0;
        } else if (normalized <= 3.0) {
            niceNormalized = 3.0;
        } else if (normalized <= 4.5) {
            niceNormalized = 4.5;
        } else if (normalized <= 6.0) {
            niceNormalized = 6.0;
        } else if (normalized <= 7.5) {
            niceNormalized = 7.5;
        } else if (normalized <= 9.0) {
            niceNormalized = 9.0;
        } else {
            niceNormalized = 10.0;
        }
        return (long) Math.ceil(niceNormalized * magnitude);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (points.isEmpty() || chartRect.width() <= 0f) {
            return super.onTouchEvent(event);
        }
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
            float touchX = Math.max(chartRect.left, Math.min(chartRect.right, event.getX()));
            float ratio = (touchX - chartRect.left) / chartRect.width();
            int index = Math.round(ratio * (points.size() - 1));
            index = Math.max(0, Math.min(points.size() - 1, index));

            if (index != selectedIndex || action == MotionEvent.ACTION_DOWN) {
                selectedIndex = index;
                invalidate();
                if (pointSelectedListener != null) {
                    pointSelectedListener.onPointSelected(points.get(selectedIndex));
                }
            }
            if (getParent() != null) {
                getParent().requestDisallowInterceptTouchEvent(true);
            }
            return true;
        } else if (action == MotionEvent.ACTION_UP) {
            performClick();
            return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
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
