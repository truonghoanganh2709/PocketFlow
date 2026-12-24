package com.example.pocketflow.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.pocketflow.model.Transaction;
import com.example.pocketflow.model.Wallet;
import com.example.pocketflow.model.WalletType;

import java.util.ArrayList;

/**
 * Quản lý cơ sở dữ liệu SQLite lưu trữ các giao dịch (thu, chi, vay, nợ) và ví tiền.
 */
public class TransactionDatabaseHelper extends SQLiteOpenHelper {
    public static final String DATABASE_NAME = "pocketflow.db";
    public static final int DATABASE_VERSION = 3;

    // Bảng transactions
    public static final String TABLE_TRANSACTIONS = "transactions";
    public static final String COLUMN_ID = "id";
    public static final String COLUMN_DESCRIPTION = "description";
    public static final String COLUMN_AMOUNT = "amount";
    public static final String COLUMN_TYPE = "type";
    public static final String COLUMN_CATEGORY = "category";
    public static final String COLUMN_DATE = "date";
    public static final String COLUMN_WALLET_ID = "wallet_id";
    public static final String COLUMN_DUE_DATE = "due_date";
    public static final String COLUMN_IS_SETTLED = "is_settled";

    // Bảng wallets
    public static final String TABLE_WALLETS = "wallets";
    public static final String COLUMN_WALLET_NAME = "name";
    public static final String COLUMN_WALLET_TYPE = "wallet_type";
    public static final String COLUMN_WALLET_INITIAL_BALANCE = "initial_balance";

    private static final String SQL_CREATE_WALLETS =
            "CREATE TABLE IF NOT EXISTS " + TABLE_WALLETS + " ("
                    + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COLUMN_WALLET_NAME + " TEXT NOT NULL, "
                    + COLUMN_WALLET_TYPE + " TEXT NOT NULL CHECK (" + COLUMN_WALLET_TYPE
                    + " IN ('CASH', 'BANK', 'SAVINGS', 'EWALLET', 'OTHER')), "
                    + COLUMN_WALLET_INITIAL_BALANCE + " INTEGER NOT NULL DEFAULT 0"
                    + ")";

    private static final String SQL_CREATE_TRANSACTIONS_V3 =
            "CREATE TABLE " + TABLE_TRANSACTIONS + " ("
                    + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COLUMN_DESCRIPTION + " TEXT NOT NULL, "
                    + COLUMN_AMOUNT + " INTEGER NOT NULL CHECK (" + COLUMN_AMOUNT + " > 0), "
                    + COLUMN_TYPE + " TEXT NOT NULL CHECK (" + COLUMN_TYPE
                    + " IN ('INCOME', 'EXPENSE', 'DEBT', 'LOAN')), "
                    + COLUMN_CATEGORY + " TEXT NOT NULL, "
                    + COLUMN_DATE + " TEXT NOT NULL, "
                    + COLUMN_WALLET_ID + " INTEGER NOT NULL DEFAULT 1, "
                    + COLUMN_DUE_DATE + " TEXT, "
                    + COLUMN_IS_SETTLED + " INTEGER NOT NULL DEFAULT 0"
                    + ")";

    private boolean lastReadFailed = false;

    public TransactionDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    public TransactionDatabaseHelper(Context context, String databaseName) {
        super(context, databaseName, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_WALLETS);
        seedDefaultWallets(db);
        db.execSQL(SQL_CREATE_TRANSACTIONS_V3);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.beginTransaction();
            try {
                db.execSQL(SQL_CREATE_WALLETS);
                if (countRows(db, TABLE_WALLETS) == 0) {
                    seedDefaultWallets(db);
                }
                db.execSQL(
                        "CREATE TABLE transactions_v2 ("
                                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                                + COLUMN_DESCRIPTION + " TEXT NOT NULL, "
                                + COLUMN_AMOUNT + " INTEGER NOT NULL CHECK (" + COLUMN_AMOUNT + " > 0), "
                                + COLUMN_TYPE + " TEXT NOT NULL CHECK (" + COLUMN_TYPE
                                + " IN ('INCOME', 'EXPENSE', 'DEBT', 'LOAN')), "
                                + COLUMN_CATEGORY + " TEXT NOT NULL, "
                                + COLUMN_DATE + " TEXT NOT NULL, "
                                + COLUMN_WALLET_ID + " INTEGER NOT NULL DEFAULT 1"
                                + ")"
                );
                db.execSQL(
                        "INSERT INTO transactions_v2 ("
                                + COLUMN_ID + ", " + COLUMN_DESCRIPTION + ", " + COLUMN_AMOUNT + ", "
                                + COLUMN_TYPE + ", " + COLUMN_CATEGORY + ", " + COLUMN_DATE + ", "
                                + COLUMN_WALLET_ID + ") "
                                + "SELECT "
                                + COLUMN_ID + ", " + COLUMN_DESCRIPTION + ", " + COLUMN_AMOUNT + ", "
                                + COLUMN_TYPE + ", " + COLUMN_CATEGORY + ", " + COLUMN_DATE + ", 1 "
                                + "FROM " + TABLE_TRANSACTIONS
                );
                db.execSQL("DROP TABLE " + TABLE_TRANSACTIONS);
                db.execSQL("ALTER TABLE transactions_v2 RENAME TO " + TABLE_TRANSACTIONS);
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }
        if (oldVersion < 3) {
            db.beginTransaction();
            try {
                db.execSQL("ALTER TABLE " + TABLE_TRANSACTIONS + " ADD COLUMN " + COLUMN_DUE_DATE + " TEXT");
                db.execSQL("ALTER TABLE " + TABLE_TRANSACTIONS + " ADD COLUMN " + COLUMN_IS_SETTLED + " INTEGER NOT NULL DEFAULT 0");
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }
    }

    private void seedDefaultWallets(SQLiteDatabase db) {
        insertSeedWallet(db, "Ti\u1EC1n m\u1EB7t", WalletType.CASH.getCode(), 0L);
        insertSeedWallet(db, "T\u00E0i kho\u1EA3n ng\u00E2n h\u00E0ng", WalletType.BANK.getCode(), 0L);
        insertSeedWallet(db, "Kho\u1EA3n ti\u1EBFt ki\u1EC7m", WalletType.SAVINGS.getCode(), 0L);
    }

    private void insertSeedWallet(SQLiteDatabase db, String name, String walletType, long initialBalance) {
        ContentValues values = new ContentValues();
        values.put(COLUMN_WALLET_NAME, name);
        values.put(COLUMN_WALLET_TYPE, walletType);
        values.put(COLUMN_WALLET_INITIAL_BALANCE, initialBalance);
        db.insert(TABLE_WALLETS, null, values);
    }

    private int countRows(SQLiteDatabase db, String tableName) {
        try (Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + tableName, null)) {
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
        }
        return 0;
    }

    public boolean didLastReadFail() {
        return lastReadFailed;
    }

    // ==================== Transaction CRUD ====================

    public long insertTransaction(Transaction transaction) {
        if (transaction == null) {
            return -1L;
        }
        try {
            SQLiteDatabase db = getWritableDatabase();
            ContentValues values = toContentValues(transaction);
            long rowId = db.insert(TABLE_TRANSACTIONS, null, values);
            if (rowId > 0L) {
                transaction.setId(rowId);
            }
            return rowId;
        } catch (RuntimeException e) {
            return -1L;
        }
    }

    public boolean updateTransaction(Transaction transaction) {
        if (transaction == null || transaction.getId() <= 0L) {
            return false;
        }
        try {
            SQLiteDatabase db = getWritableDatabase();
            ContentValues values = toContentValues(transaction);
            int rowsAffected = db.update(
                    TABLE_TRANSACTIONS,
                    values,
                    COLUMN_ID + " = ?",
                    new String[]{String.valueOf(transaction.getId())}
            );
            return rowsAffected == 1;
        } catch (RuntimeException e) {
            return false;
        }
    }

    public boolean deleteTransaction(long id) {
        if (id <= 0L) {
            return false;
        }
        try {
            SQLiteDatabase db = getWritableDatabase();
            int rowsAffected = db.delete(
                    TABLE_TRANSACTIONS,
                    COLUMN_ID + " = ?",
                    new String[]{String.valueOf(id)}
            );
            return rowsAffected > 0;
        } catch (RuntimeException e) {
            return false;
        }
    }

    public Transaction getTransactionById(long id) {
        lastReadFailed = false;
        if (id <= 0L) {
            return null;
        }
        try {
            SQLiteDatabase db = getReadableDatabase();
            try (Cursor cursor = db.query(
                    TABLE_TRANSACTIONS,
                    null,
                    COLUMN_ID + " = ?",
                    new String[]{String.valueOf(id)},
                    null,
                    null,
                    null
            )) {
                if (cursor.moveToFirst()) {
                    return fromCursor(cursor);
                }
                return null;
            }
        } catch (RuntimeException e) {
            lastReadFailed = true;
            return null;
        }
    }

    public ArrayList<Transaction> getAllTransactions() {
        lastReadFailed = false;
        ArrayList<Transaction> result = new ArrayList<>();
        try {
            SQLiteDatabase db = getReadableDatabase();
            try (Cursor cursor = db.query(
                    TABLE_TRANSACTIONS,
                    null,
                    null,
                    null,
                    null,
                    null,
                    COLUMN_DATE + " DESC, " + COLUMN_ID + " DESC"
            )) {
                while (cursor.moveToNext()) {
                    result.add(fromCursor(cursor));
                }
            }
        } catch (RuntimeException e) {
            lastReadFailed = true;
        }
        return result;
    }

    public ArrayList<Transaction> getTransactionsByType(String type) {
        lastReadFailed = false;
        ArrayList<Transaction> result = new ArrayList<>();
        if (type == null) {
            return result;
        }
        try {
            SQLiteDatabase db = getReadableDatabase();
            try (Cursor cursor = db.query(
                    TABLE_TRANSACTIONS,
                    null,
                    COLUMN_TYPE + " = ?",
                    new String[]{type},
                    null,
                    null,
                    COLUMN_DATE + " DESC, " + COLUMN_ID + " DESC"
            )) {
                while (cursor.moveToNext()) {
                    result.add(fromCursor(cursor));
                }
            }
        } catch (RuntimeException e) {
            lastReadFailed = true;
        }
        return result;
    }

    // ==================== Wallet CRUD ====================

    public long insertWallet(Wallet wallet) {
        if (wallet == null) {
            return -1L;
        }
        try {
            SQLiteDatabase db = getWritableDatabase();
            ContentValues values = toWalletValues(wallet);
            long rowId = db.insert(TABLE_WALLETS, null, values);
            if (rowId > 0L) {
                wallet.setId(rowId);
            }
            return rowId;
        } catch (RuntimeException e) {
            return -1L;
        }
    }

    public boolean updateWallet(Wallet wallet) {
        if (wallet == null || wallet.getId() <= 0L) {
            return false;
        }
        try {
            SQLiteDatabase db = getWritableDatabase();
            ContentValues values = toWalletValues(wallet);
            int rowsAffected = db.update(
                    TABLE_WALLETS,
                    values,
                    COLUMN_ID + " = ?",
                    new String[]{String.valueOf(wallet.getId())}
            );
            return rowsAffected == 1;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * Xóa ví: chuyển toàn bộ giao dịch và số dư ban đầu sang ví nhận để tổng tài sản không đổi.
     */
    public boolean deleteWallet(long walletId, long fallbackWalletId) {
        if (walletId <= 0L || fallbackWalletId <= 0L || walletId == fallbackWalletId) {
            return false;
        }
        try {
            SQLiteDatabase db = getWritableDatabase();
            db.beginTransaction();
            try {
                ContentValues reassign = new ContentValues();
                reassign.put(COLUMN_WALLET_ID, fallbackWalletId);
                db.update(
                        TABLE_TRANSACTIONS,
                        reassign,
                        COLUMN_WALLET_ID + " = ?",
                        new String[]{String.valueOf(walletId)}
                );
                db.execSQL(
                        "UPDATE " + TABLE_WALLETS
                                + " SET " + COLUMN_WALLET_INITIAL_BALANCE + " = " + COLUMN_WALLET_INITIAL_BALANCE
                                + " + COALESCE((SELECT " + COLUMN_WALLET_INITIAL_BALANCE + " FROM " + TABLE_WALLETS
                                + " WHERE " + COLUMN_ID + " = ?), 0)"
                                + " WHERE " + COLUMN_ID + " = ?",
                        new Object[]{walletId, fallbackWalletId}
                );
                int deleted = db.delete(
                        TABLE_WALLETS,
                        COLUMN_ID + " = ?",
                        new String[]{String.valueOf(walletId)}
                );
                if (deleted > 0) {
                    db.setTransactionSuccessful();
                    return true;
                }
                return false;
            } finally {
                db.endTransaction();
            }
        } catch (RuntimeException e) {
            return false;
        }
    }

    public Wallet getWalletById(long id) {
        if (id <= 0L) {
            return null;
        }
        try {
            SQLiteDatabase db = getReadableDatabase();
            try (Cursor cursor = db.query(
                    TABLE_WALLETS,
                    null,
                    COLUMN_ID + " = ?",
                    new String[]{String.valueOf(id)},
                    null,
                    null,
                    null
            )) {
                if (cursor.moveToFirst()) {
                    return walletFromCursor(cursor);
                }
                return null;
            }
        } catch (RuntimeException e) {
            return null;
        }
    }

    public ArrayList<Wallet> getAllWallets() {
        ArrayList<Wallet> result = new ArrayList<>();
        try {
            SQLiteDatabase db = getReadableDatabase();
            try (Cursor cursor = db.query(
                    TABLE_WALLETS,
                    null,
                    null,
                    null,
                    null,
                    null,
                    COLUMN_ID + " ASC"
            )) {
                while (cursor.moveToNext()) {
                    result.add(walletFromCursor(cursor));
                }
            }
        } catch (RuntimeException e) {
            lastReadFailed = true;
        }
        return result;
    }

    public int getTransactionCountForWallet(long walletId) {
        try {
            SQLiteDatabase db = getReadableDatabase();
            try (Cursor cursor = db.rawQuery(
                    "SELECT COUNT(*) FROM " + TABLE_TRANSACTIONS + " WHERE " + COLUMN_WALLET_ID + " = ?",
                    new String[]{String.valueOf(walletId)}
            )) {
                if (cursor.moveToFirst()) {
                    return cursor.getInt(0);
                }
            }
        } catch (RuntimeException e) {
            return 0;
        }
        return 0;
    }

    /**
     * Tất toán một khoản chưa tất toán và tạo giao dịch đối ứng trong cùng một transaction.
     * Trả về false nếu khoản này đã tất toán trước đó, để không tạo giao dịch đối ứng hai lần.
     */
    public boolean settleDebtOrLoanTransaction(long originalTxId, Transaction settlementTx) {
        if (originalTxId <= 0L || settlementTx == null) {
            return false;
        }
        ContentValues updateValues = new ContentValues();
        updateValues.put(COLUMN_IS_SETTLED, 1);
        return settleWithValues(originalTxId, updateValues, settlementTx);
    }

    /**
     * Lưu nội dung đã sửa của khoản vay/cho vay đồng thời tất toán khoản đó.
     */
    public boolean updateAndSettleTransaction(Transaction transaction, Transaction settlementTx) {
        if (transaction == null || transaction.getId() <= 0L || settlementTx == null) {
            return false;
        }
        ContentValues updateValues = toContentValues(transaction);
        updateValues.put(COLUMN_IS_SETTLED, 1);
        return settleWithValues(transaction.getId(), updateValues, settlementTx);
    }

    private boolean settleWithValues(long originalTxId, ContentValues updateValues, Transaction settlementTx) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            db.beginTransaction();
            try {
                int rows = db.update(
                        TABLE_TRANSACTIONS,
                        updateValues,
                        COLUMN_ID + " = ? AND " + COLUMN_IS_SETTLED + " = 0",
                        new String[]{String.valueOf(originalTxId)}
                );
                if (rows != 1) {
                    return false;
                }
                long insertedId = db.insert(TABLE_TRANSACTIONS, null, toContentValues(settlementTx));
                if (insertedId <= 0L) {
                    return false;
                }
                settlementTx.setId(insertedId);
                db.setTransactionSuccessful();
                return true;
            } finally {
                db.endTransaction();
            }
        } catch (RuntimeException e) {
            return false;
        }
    }

    private ContentValues toContentValues(Transaction transaction) {
        ContentValues values = new ContentValues();
        values.put(COLUMN_DESCRIPTION, transaction.getDescription());
        values.put(COLUMN_AMOUNT, transaction.getAmount());
        values.put(COLUMN_TYPE, transaction.getType());
        values.put(COLUMN_CATEGORY, transaction.getCategory());
        values.put(COLUMN_DATE, transaction.getDate());
        long walletId = transaction.getWalletId() > 0L
                ? transaction.getWalletId()
                : Transaction.DEFAULT_WALLET_ID;
        values.put(COLUMN_WALLET_ID, walletId);
        if (transaction.getDueDate() != null && !transaction.getDueDate().isEmpty()) {
            values.put(COLUMN_DUE_DATE, transaction.getDueDate());
        } else {
            values.putNull(COLUMN_DUE_DATE);
        }
        values.put(COLUMN_IS_SETTLED, transaction.isSettled() ? 1 : 0);
        return values;
    }

    private Transaction fromCursor(Cursor cursor) {
        long id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID));
        String description = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DESCRIPTION));
        long amount = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_AMOUNT));
        String type = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TYPE));
        String category = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CATEGORY));
        String date = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DATE));
        int walletCol = cursor.getColumnIndex(COLUMN_WALLET_ID);
        long walletId = (walletCol >= 0) ? cursor.getLong(walletCol) : Transaction.DEFAULT_WALLET_ID;
        int dueCol = cursor.getColumnIndex(COLUMN_DUE_DATE);
        String dueDate = (dueCol >= 0 && !cursor.isNull(dueCol)) ? cursor.getString(dueCol) : null;
        int settledCol = cursor.getColumnIndex(COLUMN_IS_SETTLED);
        boolean settled = (settledCol >= 0) && cursor.getInt(settledCol) == 1;
        return new Transaction(id, description, amount, type, category, date, walletId, dueDate, settled);
    }

    private ContentValues toWalletValues(Wallet wallet) {
        ContentValues values = new ContentValues();
        values.put(COLUMN_WALLET_NAME, wallet.getName());
        values.put(COLUMN_WALLET_TYPE, wallet.getWalletType());
        values.put(COLUMN_WALLET_INITIAL_BALANCE, wallet.getInitialBalance());
        return values;
    }

    private Wallet walletFromCursor(Cursor cursor) {
        long id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID));
        String name = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_WALLET_NAME));
        String walletType = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_WALLET_TYPE));
        long initialBalance = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_WALLET_INITIAL_BALANCE));
        return new Wallet(id, name, walletType, initialBalance);
    }
}
