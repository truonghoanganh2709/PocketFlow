package com.example.pocketflow.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Tiện ích định dạng tiền tệ VND theo chuẩn Việt Nam (ví dụ: 1.500.000 ₫).
 */
public final class CurrencyUtils {
    private static final String VND_SYMBOL = " \u20AB";

    private CurrencyUtils() {
    }

    private static DecimalFormat createFormatter() {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(new Locale("vi", "VN"));
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        DecimalFormat format = new DecimalFormat("#,##0", symbols);
        format.setGroupingUsed(true);
        format.setGroupingSize(3);
        return format;
    }

    public static String formatVnd(long amount) {
        return createFormatter().format(amount) + VND_SYMBOL;
    }

    public static String formatSignedVnd(long amount, boolean isIncome) {
        long absoluteAmount = Math.abs(amount);
        String prefix = isIncome ? "+" : "-";
        return prefix + createFormatter().format(absoluteAmount) + VND_SYMBOL;
    }

    /**
     * Định dạng rút gọn cho nhãn trục Y của biểu đồ (ví dụ: 0, 50K, 1,5Tr, 1,2Tỷ).
     */
    public static String formatCompactVnd(long amount) {
        if (amount == 0L) {
            return "0";
        }
        String sign = amount < 0L ? "-" : "";
        long abs = Math.abs(amount);
        if (abs < 1_000L) {
            return sign + abs;
        }
        if (abs < 1_000_000L) {
            return sign + formatCompactUnit(abs / 1_000.0) + "K";
        }
        if (abs < 1_000_000_000L) {
            return sign + formatCompactUnit(abs / 1_000_000.0) + "Tr";
        }
        return sign + formatCompactUnit(abs / 1_000_000_000.0) + "T\u1EF7";
    }

    private static String formatCompactUnit(double value) {
        long roundedTenth = Math.round(value * 10.0);
        if (roundedTenth % 10L == 0L) {
            return String.valueOf(roundedTenth / 10L);
        }
        return (roundedTenth / 10L) + "," + (roundedTenth % 10L);
    }
}
