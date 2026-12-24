package com.example.pocketflow.model;

/**
 * Thông tin ví kèm số dư hiện tại được tính từ số dư ban đầu và các giao dịch.
 */
public class WalletSummary {
    private final Wallet wallet;
    private final long currentBalance;

    public WalletSummary(Wallet wallet, long currentBalance) {
        this.wallet = wallet;
        this.currentBalance = currentBalance;
    }

    public Wallet getWallet() {
        return wallet;
    }

    public long getCurrentBalance() {
        return currentBalance;
    }
}
