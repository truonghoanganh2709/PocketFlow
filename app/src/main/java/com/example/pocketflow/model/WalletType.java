package com.example.pocketflow.model;

import androidx.annotation.StringRes;

import com.example.pocketflow.R;

/**
 * Các loại ví có sẵn để người dùng tạo ví tùy chọn.
 */
public enum WalletType {
    CASH("CASH", R.string.wallet_type_cash),
    BANK("BANK", R.string.wallet_type_bank),
    SAVINGS("SAVINGS", R.string.wallet_type_savings),
    EWALLET("EWALLET", R.string.wallet_type_ewallet),
    OTHER("OTHER", R.string.wallet_type_other);

    private final String code;
    @StringRes
    private final int labelResId;

    WalletType(String code, @StringRes int labelResId) {
        this.code = code;
        this.labelResId = labelResId;
    }

    public String getCode() {
        return code;
    }

    @StringRes
    public int getLabelResId() {
        return labelResId;
    }

    public static WalletType fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (WalletType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return null;
    }

    public static boolean isValidCode(String code) {
        return fromCode(code) != null;
    }
}
