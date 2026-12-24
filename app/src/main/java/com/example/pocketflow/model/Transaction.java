package com.example.pocketflow.model;

/**
 * Đại diện cho một giao dịch thu nhập, chi tiêu hoặc vay/nợ gắn với một ví.
 */
public class Transaction {
    public static final long DEFAULT_WALLET_ID = 1L;

    private long id;
    private String description;
    private long amount;
    private String type;
    private String category;
    private String date; // ISO yyyy-MM-dd
    private long walletId = DEFAULT_WALLET_ID;
    private String dueDate; // ISO yyyy-MM-dd, tùy chọn cho khoản vay/nợ
    private boolean settled = false;

    public Transaction() {
    }

    public Transaction(String description, long amount, String type, String category, String date) {
        this(0L, description, amount, type, category, date, DEFAULT_WALLET_ID, null, false);
    }

    public Transaction(long id, String description, long amount, String type, String category, String date) {
        this(id, description, amount, type, category, date, DEFAULT_WALLET_ID, null, false);
    }

    public Transaction(String description, long amount, String type, String category, String date, long walletId) {
        this(0L, description, amount, type, category, date, walletId, null, false);
    }

    public Transaction(long id, String description, long amount, String type, String category, String date, long walletId) {
        this(id, description, amount, type, category, date, walletId, null, false);
    }

    public Transaction(
            long id,
            String description,
            long amount,
            String type,
            String category,
            String date,
            long walletId,
            String dueDate,
            boolean settled
    ) {
        this.id = id;
        this.description = description;
        this.amount = amount;
        this.type = type;
        this.category = category;
        this.date = date;
        this.walletId = walletId > 0L ? walletId : DEFAULT_WALLET_ID;
        this.dueDate = (dueDate != null && !dueDate.trim().isEmpty()) ? dueDate.trim() : null;
        this.settled = settled;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public long getAmount() {
        return amount;
    }

    public void setAmount(long amount) {
        this.amount = amount;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public long getWalletId() {
        return walletId;
    }

    public void setWalletId(long walletId) {
        this.walletId = walletId > 0L ? walletId : DEFAULT_WALLET_ID;
    }

    public String getDueDate() {
        return dueDate;
    }

    public void setDueDate(String dueDate) {
        this.dueDate = (dueDate != null && !dueDate.trim().isEmpty()) ? dueDate.trim() : null;
    }

    public boolean isSettled() {
        return settled;
    }

    public void setSettled(boolean settled) {
        this.settled = settled;
    }

    public boolean isTrackableDebtOrLoan() {
        return (TransactionType.DEBT.equals(type) || TransactionType.LOAN.equals(type))
                && !Category.isSettlementCategory(category);
    }
}
