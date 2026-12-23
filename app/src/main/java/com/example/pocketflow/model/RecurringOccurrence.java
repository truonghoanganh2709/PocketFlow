package com.example.pocketflow.model;

public final class RecurringOccurrence {
    public static final String DUE="DUE", CONFIRMED="CONFIRMED", SKIPPED="SKIPPED";
    private final long id, scheduleId; private final String occurrenceDate, state; private final Long resultingTransactionId;
    public RecurringOccurrence(long id,long scheduleId,String date,String state,Long transactionId){this.id=id;this.scheduleId=scheduleId;this.occurrenceDate=date;this.state=state;this.resultingTransactionId=transactionId;}
    public long getId(){return id;} public long getScheduleId(){return scheduleId;} public String getOccurrenceDate(){return occurrenceDate;} public String getState(){return state;} public Long getResultingTransactionId(){return resultingTransactionId;}
}
