package com.example.pocketflow.util;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Tiện ích xử lý và định dạng ngày cục bộ theo chuẩn yyyy-MM-dd (lưu trữ) và dd/MM/yyyy (hiển thị).
 */
public final class DateUtils {
    private static final String ISO_DATE_PATTERN = "yyyy-MM-dd";
    private static final String DISPLAY_DATE_PATTERN = "dd/MM/yyyy";
    private static final String MONTH_KEY_PATTERN = "yyyy-MM";
    private static final String DISPLAY_MONTH_PATTERN = "MM/yyyy";

    private DateUtils() {
    }

    public static String getTodayIsoDate() {
        Calendar calendar = Calendar.getInstance();
        return formatIsoDate(
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.DAY_OF_MONTH)
        );
    }

    public static String getCurrentMonthKey() {
        Calendar calendar = Calendar.getInstance();
        return String.format(
                Locale.US,
                "%04d-%02d",
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1
        );
    }

    public static String formatIsoDate(int year, int month1Based, int dayOfMonth) {
        return String.format(Locale.US, "%04d-%02d-%02d", year, month1Based, dayOfMonth);
    }

    public static String formatDisplayDate(String isoDate) {
        int[] parts = parseIsoDateParts(isoDate);
        if (parts == null) {
            return "";
        }
        return String.format(Locale.US, "%02d/%02d/%04d", parts[2], parts[1], parts[0]);
    }

    public static String formatDisplayMonth(String monthKey) {
        if (!isValidMonthKey(monthKey)) {
            return "";
        }
        String year = monthKey.substring(0, 4);
        String month = monthKey.substring(5, 7);
        return month + "/" + year;
    }

    /**
     * Phân tích chuỗi yyyy-MM-dd nghiêm ngặt (từ chối ngày không tồn tại như 2026-02-30).
     *
     * @return mảng {year, month1Based, dayOfMonth} hoặc null nếu không hợp lệ.
     */
    public static int[] parseIsoDateParts(String isoDate) {
        if (isoDate == null || isoDate.length() != 10) {
            return null;
        }
        if (isoDate.charAt(4) != '-' || isoDate.charAt(7) != '-') {
            return null;
        }
        for (int i = 0; i < 10; i++) {
            if (i == 4 || i == 7) {
                continue;
            }
            if (!Character.isDigit(isoDate.charAt(i))) {
                return null;
            }
        }
        SimpleDateFormat sdf = new SimpleDateFormat(ISO_DATE_PATTERN, Locale.US);
        sdf.setLenient(false);
        ParsePosition pos = new ParsePosition(0);
        Date parsed = sdf.parse(isoDate, pos);
        if (parsed == null || pos.getIndex() != isoDate.length()) {
            return null;
        }
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(parsed);
        return new int[]{
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.DAY_OF_MONTH)
        };
    }

    public static boolean isValidMonthKey(String monthKey) {
        if (monthKey == null || monthKey.length() != 7 || monthKey.charAt(4) != '-') {
            return false;
        }
        for (int i = 0; i < 7; i++) {
            if (i == 4) {
                continue;
            }
            if (!Character.isDigit(monthKey.charAt(i))) {
                return false;
            }
        }
        int month = Integer.parseInt(monthKey.substring(5, 7));
        return month >= 1 && month <= 12;
    }

    public static boolean isFutureDate(String isoDate, String todayIsoDate) {
        if (parseIsoDateParts(isoDate) == null || parseIsoDateParts(todayIsoDate) == null) {
            return false;
        }
        return isoDate.compareTo(todayIsoDate) > 0;
    }

    public static String shiftMonthKey(String monthKey, int monthDelta) {
        if (!isValidMonthKey(monthKey)) {
            return monthKey;
        }
        int year = Integer.parseInt(monthKey.substring(0, 4));
        int month1Based = Integer.parseInt(monthKey.substring(5, 7));
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, month1Based - 1, 1);
        calendar.add(Calendar.MONTH, monthDelta);
        return String.format(
                Locale.US,
                "%04d-%02d",
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1
        );
    }

    public static int getDaysInMonth(String monthKey) {
        if (!isValidMonthKey(monthKey)) {
            return 30;
        }
        int year = Integer.parseInt(monthKey.substring(0, 4));
        int month1Based = Integer.parseInt(monthKey.substring(5, 7));
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, month1Based - 1, 1);
        return calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
    }

    public static boolean isAfterMonth(String monthKey, String referenceMonthKey) {
        if (!isValidMonthKey(monthKey) || !isValidMonthKey(referenceMonthKey)) {
            return false;
        }
        return monthKey.compareTo(referenceMonthKey) > 0;
    }

    public static long getEndOfTodayMillis() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 23);
        calendar.set(Calendar.MINUTE, 59);
        calendar.set(Calendar.SECOND, 59);
        calendar.set(Calendar.MILLISECOND, 999);
        return calendar.getTimeInMillis();
    }

    /**
     * Trả về số ngày từ startIsoDate đến endIsoDate (end - start).
     * Trả về Integer.MAX_VALUE nếu một trong hai ngày không hợp lệ.
     */
    public static int daysBetweenIsoDates(String startIsoDate, String endIsoDate) {
        int[] start = parseIsoDateParts(startIsoDate);
        int[] end = parseIsoDateParts(endIsoDate);
        if (start == null || end == null) {
            return Integer.MAX_VALUE;
        }
        Calendar cStart = Calendar.getInstance();
        cStart.clear();
        cStart.set(start[0], start[1] - 1, start[2], 12, 0, 0);
        Calendar cEnd = Calendar.getInstance();
        cEnd.clear();
        cEnd.set(end[0], end[1] - 1, end[2], 12, 0, 0);
        long diffMillis = cEnd.getTimeInMillis() - cStart.getTimeInMillis();
        return (int) Math.round(diffMillis / 86_400_000.0);
    }

    public static String shiftIsoDate(String isoDate, int dayDelta) {
        int[] parts = parseIsoDateParts(isoDate);
        if (parts == null) {
            return isoDate;
        }
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(parts[0], parts[1] - 1, parts[2]);
        calendar.add(Calendar.DAY_OF_MONTH, dayDelta);
        return formatIsoDate(
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.DAY_OF_MONTH)
        );
    }
}
