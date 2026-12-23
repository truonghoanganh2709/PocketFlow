package com.example.pocketflow.repository;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import com.example.pocketflow.database.TransactionDatabaseHelper;
import com.example.pocketflow.model.RecurringOccurrence;
import com.example.pocketflow.model.RecurringSchedule;
import com.example.pocketflow.model.Transaction;
import java.util.ArrayList;

/** CRUD boundary for schedules and their unique local occurrences. */
public final class RecurringRepository implements AutoCloseable {
    private final TransactionDatabaseHelper helper;
    public RecurringRepository(Context context){helper=new TransactionDatabaseHelper(context.getApplicationContext());}
    public long create(RecurringSchedule schedule){ContentValues v=values(schedule);v.remove("id");if(schedule.getCreatedAt()==null)v.put("created_at",String.valueOf(System.currentTimeMillis()));if(schedule.getUpdatedAt()==null)v.put("updated_at",String.valueOf(System.currentTimeMillis()));return db().insertOrThrow("recurring_schedules",null,v);}
    public boolean update(RecurringSchedule schedule){if(schedule==null||schedule.getId()<=0)return false;ContentValues v=values(schedule);v.remove("id");v.remove("created_at");v.put("updated_at",String.valueOf(System.currentTimeMillis()));return db().update("recurring_schedules",v,"id=?",new String[]{String.valueOf(schedule.getId())})==1;}
    public RecurringSchedule get(long id){try(Cursor c=db().query("recurring_schedules",null,"id=?",new String[]{String.valueOf(id)},null,null,null)){return c.moveToFirst()?readSchedule(c):null;}}
    public ArrayList<RecurringSchedule> getAll(){ArrayList<RecurringSchedule> rows=new ArrayList<>();try(Cursor c=db().query("recurring_schedules",null,"status!='DELETED'",null,null,null,"next_due_date, id")){while(c.moveToNext())rows.add(readSchedule(c));}return rows;}
    public boolean setStatus(long id,String status){if(!(RecurringSchedule.ACTIVE.equals(status)||RecurringSchedule.PAUSED.equals(status)||RecurringSchedule.DELETED.equals(status)))return false;ContentValues v=new ContentValues();v.put("status",status);v.put("updated_at",String.valueOf(System.currentTimeMillis()));return db().update("recurring_schedules",v,"id=?",new String[]{String.valueOf(id)})==1;}
    public long createOccurrence(long scheduleId,String date){ContentValues v=new ContentValues();v.put("schedule_id",scheduleId);v.put("occurrence_date",date);v.put("state",RecurringOccurrence.DUE);return db().insertOrThrow("recurring_occurrences",null,v);}
    public RecurringOccurrence getOccurrence(long scheduleId,String date){try(Cursor c=db().query("recurring_occurrences",null,"schedule_id=? AND occurrence_date=?",new String[]{String.valueOf(scheduleId),date},null,null,null)){return c.moveToFirst()?readOccurrence(c):null;}}
    public ArrayList<RecurringOccurrence> getOccurrences(long scheduleId){ArrayList<RecurringOccurrence> rows=new ArrayList<>();try(Cursor c=db().query("recurring_occurrences",null,"schedule_id=?",new String[]{String.valueOf(scheduleId)},null,null,"occurrence_date DESC, id DESC")){while(c.moveToNext())rows.add(readOccurrence(c));}return rows;}
    public boolean advance(long scheduleId,String expectedDue,String nextDue){SQLiteDatabase database=db();ContentValues values=new ContentValues();values.put("next_due_date",nextDue);values.put("updated_at",String.valueOf(System.currentTimeMillis()));return database.update("recurring_schedules",values,"id=? AND status='ACTIVE' AND next_due_date=?",new String[]{String.valueOf(scheduleId),expectedDue})==1;}
    /** Confirms one due item and writes its transaction, occurrence state, and next due date atomically. */
    public long confirm(long scheduleId,String dueDate,String nextDueDate){
        SQLiteDatabase database=db();database.beginTransaction();
        try {
            RecurringOccurrence prior=getOccurrence(scheduleId,dueDate);
            if(prior!=null&&RecurringOccurrence.CONFIRMED.equals(prior.getState()))return prior.getResultingTransactionId()==null?-1:prior.getResultingTransactionId();
            RecurringSchedule schedule=get(scheduleId);
            if(schedule==null||!RecurringSchedule.ACTIVE.equals(schedule.getStatus())||!dueDate.equals(schedule.getNextDueDate()))return -1;
            if(prior!=null&&!RecurringOccurrence.DUE.equals(prior.getState()))return -1;
            long occurrenceId=prior==null?createOccurrence(scheduleId,dueDate):prior.getId();
            ContentValues transaction=new ContentValues();transaction.put("description",schedule.getDescription());transaction.put("amount",schedule.getAmount());transaction.put("type",schedule.getType());transaction.put("category",schedule.getCategory());transaction.put("date",dueDate);
            long transactionId=database.insertOrThrow("transactions",null,transaction);
            ContentValues occurrence=new ContentValues();occurrence.put("state",RecurringOccurrence.CONFIRMED);occurrence.put("resulting_transaction_id",transactionId);
            if(database.update("recurring_occurrences",occurrence,"id=? AND state='DUE'",new String[]{String.valueOf(occurrenceId)})!=1)return -1;
            ContentValues advance=new ContentValues();advance.put("next_due_date",nextDueDate);advance.put("updated_at",String.valueOf(System.currentTimeMillis()));
            if(database.update("recurring_schedules",advance,"id=? AND status='ACTIVE' AND next_due_date=?",new String[]{String.valueOf(scheduleId),dueDate})!=1)return -1;
            database.setTransactionSuccessful();return transactionId;
        } finally { database.endTransaction(); }
    }
    public boolean skip(long scheduleId,String dueDate,String nextDueDate){SQLiteDatabase database=db();database.beginTransaction();try{RecurringSchedule schedule=get(scheduleId);if(schedule==null||!RecurringSchedule.ACTIVE.equals(schedule.getStatus())||!dueDate.equals(schedule.getNextDueDate()))return false;RecurringOccurrence prior=getOccurrence(scheduleId,dueDate);if(prior==null)createOccurrence(scheduleId,dueDate);else if(!RecurringOccurrence.DUE.equals(prior.getState()))return false;ContentValues occurrence=new ContentValues();occurrence.put("state",RecurringOccurrence.SKIPPED);long id=prior==null?getOccurrence(scheduleId,dueDate).getId():prior.getId();if(database.update("recurring_occurrences",occurrence,"id=? AND state='DUE'",new String[]{String.valueOf(id)})!=1)return false;ContentValues advance=new ContentValues();advance.put("next_due_date",nextDueDate);advance.put("updated_at",String.valueOf(System.currentTimeMillis()));if(database.update("recurring_schedules",advance,"id=? AND status='ACTIVE' AND next_due_date=?",new String[]{String.valueOf(scheduleId),dueDate})!=1)return false;database.setTransactionSuccessful();return true;}finally{database.endTransaction();}}
    public SQLiteDatabase database(){return db();}
    private SQLiteDatabase db(){return helper.getWritableDatabase();}
    private ContentValues values(RecurringSchedule s){ContentValues v=new ContentValues();v.put("id",s.getId());v.put("description",s.getDescription());v.put("amount",s.getAmount());v.put("type",s.getType());v.put("category",s.getCategory());v.put("frequency",s.getFrequency());v.put("interval",s.getInterval());v.put("start_date",s.getStartDate());v.put("end_date",s.getEndDate());v.put("next_due_date",s.getNextDueDate());v.put("status",s.getStatus());v.put("created_at",s.getCreatedAt());v.put("updated_at",s.getUpdatedAt());return v;}
    private RecurringSchedule readSchedule(Cursor c){return new RecurringSchedule(c.getLong(0),c.getString(1),c.getLong(2),c.getString(3),c.getString(4),c.getString(5),c.getInt(6),c.getString(7),c.getString(8),c.getString(9),c.getString(10),c.getString(11),c.getString(12));}
    private RecurringOccurrence readOccurrence(Cursor c){long transactionId=c.isNull(4)?0:c.getLong(4);return new RecurringOccurrence(c.getLong(0),c.getLong(1),c.getString(2),c.getString(3),c.isNull(4)?null:transactionId);}
    @Override public void close(){helper.close();}
}
