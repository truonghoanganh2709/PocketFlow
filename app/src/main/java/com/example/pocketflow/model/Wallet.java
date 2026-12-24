package com.example.pocketflow.model;

/**
 * Đại diện cho một ví tiền của người dùng (ví dụ: Tiền mặt, Tài khoản ngân hàng, Khoản tiết kiệm).
 */
public class Wallet {
    private long id;
    private String name;
    private String walletType;
    private long initialBalance;

    public Wallet() {
    }

    public Wallet(String name, String walletType, long initialBalance) {
        this.id = 0L;
        this.name = name;
        this.walletType = walletType;
        this.initialBalance = initialBalance;
    }

    public Wallet(long id, String name, String walletType, long initialBalance) {
        this.id = id;
        this.name = name;
        this.walletType = walletType;
        this.initialBalance = initialBalance;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getWalletType() {
        return walletType;
    }

    public void setWalletType(String walletType) {
        this.walletType = walletType;
    }

    public long getInitialBalance() {
        return initialBalance;
    }

    public void setInitialBalance(long initialBalance) {
        this.initialBalance = initialBalance;
    }
}
