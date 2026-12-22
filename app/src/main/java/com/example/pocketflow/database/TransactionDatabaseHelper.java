package com.example.pocketflow.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import com.example.pocketflow.model.Transaction;
import java.util.ArrayList;

public class TransactionDatabaseHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "pocketflow.db";
    private static final int DATABASE_VERSION = 1;
    private static final String TABLE = "transactions";

    public TransactionDatabaseHelper(Context context) { this(context, DATABASE_NAME); }

    /** Package-visible database-name seam keeps instrumentation databases isolated. */
    TransactionDatabaseHelper(Context context, String databaseName) {
        super(context, databaseName, null, DATABASE_VERSION);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE transactions (id INTEGER PRIMARY KEY AUTOINCREMENT, description TEXT NOT NULL, amount INTEGER NOT NULL, type TEXT NOT NULL, category TEXT NOT NULL, date TEXT NOT NULL)");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Version 1 has no schema changes. Keep existing transaction rows intact.
        // Future versions must add explicit transactional migrations; never drop user data.
    }
    public long insert(Transaction item) {
        ContentValues v = values(item);
        long id = getWritableDatabase().insertOrThrow(TABLE, null, v);
        if (id <= 0) throw new IllegalStateException("SQLite did not insert the transaction");
        return id;
    }
    public boolean update(Transaction item) {
        return getWritableDatabase().update(TABLE, values(item), "id=?", new String[]{String.valueOf(item.getId())}) == 1;
    }
    public boolean delete(long id) { return getWritableDatabase().delete(TABLE, "id=?", new String[]{String.valueOf(id)}) == 1; }
    public Transaction getById(long id) {
        try (Cursor c = getReadableDatabase().query(TABLE, null, "id=?", new String[]{String.valueOf(id)}, null, null, null)) {
            return c.moveToFirst() ? read(c) : null;
        }
    }
    public ArrayList<Transaction> getAll() {
        ArrayList<Transaction> result = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query(TABLE, null, null, null, null, null, "date DESC, id DESC")) {
            while (c.moveToNext()) result.add(read(c));
        }
        return result;
    }
    private ContentValues values(Transaction t) {
        ContentValues v = new ContentValues(); v.put("description", t.getDescription()); v.put("amount", t.getAmount());
        v.put("type", t.getType()); v.put("category", t.getCategory()); v.put("date", t.getDate()); return v;
    }
    private Transaction read(Cursor c) { return new Transaction(c.getLong(0), c.getString(1), c.getLong(2), c.getString(3), c.getString(4), c.getString(5)); }
}
