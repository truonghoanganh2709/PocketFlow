package com.example.pocketflow.database;

import com.example.pocketflow.model.Category;
import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.model.TransactionType;
import com.example.pocketflow.util.DateUtils;

import java.util.ArrayList;
import java.util.Calendar;

/**
 * Tạo dữ liệu mẫu (24 giao dịch thu, chi, vay/nợ trên 2 tháng và 3 ví mặc định) phục vụ demo/kiểm thử.
 * Không tự động nạp khi mở ứng dụng.
 */
public final class SampleDataHelper {

    private static final long WALLET_CASH = 1L;
    private static final long WALLET_BANK = 2L;
    private static final long WALLET_SAVINGS = 3L;

    private SampleDataHelper() {
    }

    public static ArrayList<Transaction> buildSampleTransactions(String todayIsoDate) {
        int[] parts = DateUtils.parseIsoDateParts(todayIsoDate);
        if (parts == null) {
            parts = DateUtils.parseIsoDateParts(DateUtils.getTodayIsoDate());
        }
        int curYear = parts[0];
        int curMonth = parts[1];
        int curDay = parts[2];

        Calendar prevCal = Calendar.getInstance();
        prevCal.clear();
        prevCal.set(curYear, curMonth - 1, 1);
        prevCal.add(Calendar.DAY_OF_MONTH, -1); // ngày cuối tháng trước
        int prevYear = prevCal.get(Calendar.YEAR);
        int prevMonth = prevCal.get(Calendar.MONTH) + 1;
        int prevLastDay = prevCal.get(Calendar.DAY_OF_MONTH);

        ArrayList<Transaction> samples = new ArrayList<>();

        // 18 giao dịch trong tháng hiện tại (gồm thu, chi, vay/nợ)
        samples.add(new Transaction("Lương làm thêm", 3_500_000L, TransactionType.INCOME,
                Category.SALARY.getCode(), DateUtils.formatIsoDate(curYear, curMonth, 1), WALLET_BANK));
        samples.add(new Transaction("Tiền trọ đầu tháng", 1_200_000L, TransactionType.EXPENSE,
                Category.BILLS.getCode(), DateUtils.formatIsoDate(curYear, curMonth, 1), WALLET_BANK));
        samples.add(new Transaction("Ăn sáng bánh mì", 20_000L, TransactionType.EXPENSE,
                Category.FOOD.getCode(), dayInCurrentMonth(curYear, curMonth, curDay, 2), WALLET_CASH));
        samples.add(new Transaction("Đổ xăng xe máy", 70_000L, TransactionType.EXPENSE,
                Category.TRANSPORT.getCode(), dayInCurrentMonth(curYear, curMonth, curDay, 3), WALLET_CASH));
        samples.add(new Transaction("Mua giáo trình Android", 150_000L, TransactionType.EXPENSE,
                Category.EDUCATION.getCode(), dayInCurrentMonth(curYear, curMonth, curDay, 4), WALLET_BANK));
        samples.add(new Transaction("Thưởng dự án nhóm", 500_000L, TransactionType.INCOME,
                Category.BONUS.getCode(), dayInCurrentMonth(curYear, curMonth, curDay, 5), WALLET_BANK));
        samples.add(new Transaction("Cà phê học bài", 35_000L, TransactionType.EXPENSE,
                Category.FOOD.getCode(), dayInCurrentMonth(curYear, curMonth, curDay, 6), WALLET_CASH));
        samples.add(new Transaction("Tiền điện nước", 260_000L, TransactionType.EXPENSE,
                Category.BILLS.getCode(), dayInCurrentMonth(curYear, curMonth, curDay, 8), WALLET_BANK));
        samples.add(new Transaction("Xem phim cuối tuần", 95_000L, TransactionType.EXPENSE,
                Category.ENTERTAINMENT.getCode(), dayInCurrentMonth(curYear, curMonth, curDay, 9), WALLET_BANK));
        samples.add(new Transaction("Mua áo thun", 220_000L, TransactionType.EXPENSE,
                Category.SHOPPING.getCode(), dayInCurrentMonth(curYear, curMonth, curDay, 10), WALLET_BANK));
        samples.add(new Transaction("Lãi tiết kiệm", 120_000L, TransactionType.INCOME,
                Category.INVESTMENT.getCode(), dayInCurrentMonth(curYear, curMonth, curDay, 11), WALLET_SAVINGS));
        samples.add(new Transaction("Mua thuốc cảm", 85_000L, TransactionType.EXPENSE,
                Category.HEALTH.getCode(), dayInCurrentMonth(curYear, curMonth, curDay, 12), WALLET_CASH));
        samples.add(new Transaction("Cơm trưa căn tin", 35_000L, TransactionType.EXPENSE,
                Category.FOOD.getCode(), dayInCurrentMonth(curYear, curMonth, curDay, 14), WALLET_CASH));
        samples.add(new Transaction("Gửi xe cả tháng", 60_000L, TransactionType.EXPENSE,
                Category.TRANSPORT.getCode(), dayInCurrentMonth(curYear, curMonth, curDay, 15), WALLET_CASH));
        samples.add(new Transaction("Phụ huynh hỗ trợ", 1_000_000L, TransactionType.INCOME,
                Category.OTHER_INCOME.getCode(), dayInCurrentMonth(curYear, curMonth, curDay, 16), WALLET_SAVINGS));
        samples.add(new Transaction(0L, "Vay bạn mua sách tham khảo", 200_000L, TransactionType.DEBT,
                Category.BORROW_PERSONAL.getCode(), dayInCurrentMonth(curYear, curMonth, curDay, 18), WALLET_CASH,
                DateUtils.shiftIsoDate(todayIsoDate, 2), false));
        samples.add(new Transaction(0L, "Cho bạn mượn tiền ăn", 100_000L, TransactionType.LOAN,
                Category.LEND_PERSONAL.getCode(), dayInCurrentMonth(curYear, curMonth, curDay, 19), WALLET_CASH,
                DateUtils.shiftIsoDate(todayIsoDate, -1), false));
        samples.add(new Transaction("Ăn tối cùng bạn", 80_000L, TransactionType.EXPENSE,
                Category.FOOD.getCode(), todayIsoDate, WALLET_CASH));

        // 6 giao dịch tháng trước (gồm ngày cuối tháng trước)
        samples.add(new Transaction("Lương tháng trước", 3_000_000L, TransactionType.INCOME,
                Category.SALARY.getCode(), DateUtils.formatIsoDate(prevYear, prevMonth, 1), WALLET_BANK));
        samples.add(new Transaction("Tiền trọ tháng trước", 1_200_000L, TransactionType.EXPENSE,
                Category.BILLS.getCode(), DateUtils.formatIsoDate(prevYear, prevMonth, 2), WALLET_BANK));
        samples.add(new Transaction("Mua tai nghe", 450_000L, TransactionType.EXPENSE,
                Category.SHOPPING.getCode(), DateUtils.formatIsoDate(prevYear, prevMonth, Math.min(10, prevLastDay)), WALLET_BANK));
        samples.add(new Transaction("Học phí khóa Java", 800_000L, TransactionType.EXPENSE,
                Category.EDUCATION.getCode(), DateUtils.formatIsoDate(prevYear, prevMonth, Math.min(15, prevLastDay)), WALLET_BANK));
        samples.add(new Transaction("Khám sức khỏe", 200_000L, TransactionType.EXPENSE,
                Category.HEALTH.getCode(), DateUtils.formatIsoDate(prevYear, prevMonth, Math.min(20, prevLastDay)), WALLET_CASH));
        samples.add(new Transaction("Ăn tối cuối tháng trước", 65_000L, TransactionType.EXPENSE,
                Category.FOOD.getCode(), DateUtils.formatIsoDate(prevYear, prevMonth, prevLastDay), WALLET_CASH));

        return samples;
    }

    private static String dayInCurrentMonth(int year, int month, int todayDay, int targetDay) {
        int clampedDay = Math.min(targetDay, todayDay);
        return DateUtils.formatIsoDate(year, month, Math.max(1, clampedDay));
    }
}
