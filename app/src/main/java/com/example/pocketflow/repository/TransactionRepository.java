package com.example.pocketflow.repository;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import com.example.pocketflow.database.TransactionDatabaseHelper;
import com.example.pocketflow.model.Transaction;
import java.util.ArrayList;
import java.time.LocalDate;

/** Owns transaction CRUD and queries while the helper owns only schema lifecycle. */
public final class TransactionRepository implements AutoCloseable {
    private static final String TABLE = "transactions";
    private final TransactionDatabaseHelper databaseHelper;

    public TransactionRepository(Context context) {
        databaseHelper = new TransactionDatabaseHelper(context.getApplicationContext());
    }

    public TransactionRepository(Context context, String databaseName) {
        databaseHelper = new TransactionDatabaseHelper(context.getApplicationContext(), databaseName);
    }

    public long insert(Transaction transaction) {
        long id = database().insertOrThrow(TABLE, null, values(transaction));
        if (id <= 0) {
            throw new IllegalStateException("SQLite did not insert the transaction");
        }
        return id;
    }

    public boolean update(Transaction transaction) {
        return database().update(TABLE, values(transaction), "id=?",
                new String[]{String.valueOf(transaction.getId())}) == 1;
    }

    public boolean delete(long id) {
        return database().delete(TABLE, "id=?", new String[]{String.valueOf(id)}) == 1;
    }

    public Transaction getById(long id) {
        try (Cursor cursor = database().query(TABLE, null, "id=?",
                new String[]{String.valueOf(id)}, null, null, null)) {
            return cursor.moveToFirst() ? read(cursor) : null;
        }
    }

    public ArrayList<Transaction> getAll() {
        ArrayList<Transaction> transactions = new ArrayList<>();
        try (Cursor cursor = database().query(TABLE, null, null, null, null, null,
                "date DESC, id DESC")) {
            while (cursor.moveToNext()) {
                transactions.add(read(cursor));
            }
        }
        return transactions;
    }

    public ArrayList<Transaction> getByDateRangeAndType(LocalDate start, LocalDate end, String type) {
        ArrayList<Transaction> result = new ArrayList<>();
        if (start == null || end == null || end.isBefore(start)) return result;
        boolean filterType = type != null && !"ALL".equals(type);
        if (filterType && !("INCOME".equals(type) || "EXPENSE".equals(type))) return result;
        String selection = "date >= ? AND date <= ?" + (filterType ? " AND type=?" : "");
        String[] args = filterType
                ? new String[]{start.toString(), end.toString(), type}
                : new String[]{start.toString(), end.toString()};
        try (Cursor cursor = database().query(TABLE, null, selection, args,
                null, null, "date DESC, id DESC")) {
            while (cursor.moveToNext()) result.add(read(cursor));
        }
        return result;
    }

    private SQLiteDatabase database() {
        return databaseHelper.getWritableDatabase();
    }

    private ContentValues values(Transaction transaction) {
        ContentValues values = new ContentValues();
        values.put("description", transaction.getDescription());
        values.put("amount", transaction.getAmount());
        values.put("type", transaction.getType());
        values.put("category", transaction.getCategory());
        values.put("date", transaction.getDate());
        return values;
    }

    private Transaction read(Cursor cursor) {
        return new Transaction(cursor.getLong(0), cursor.getString(1), cursor.getLong(2),
                cursor.getString(3), cursor.getString(4), cursor.getString(5));
    }

    @Override
    public void close() {
        databaseHelper.close();
    }
}
