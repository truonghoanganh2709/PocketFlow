package com.example.pocketflow.business;

import com.example.pocketflow.model.RecurringOccurrence;
import com.example.pocketflow.model.RecurringSchedule;
import com.example.pocketflow.repository.RecurringRepository;
import java.time.LocalDate;
import java.util.ArrayList;

/** Validates schedules and coordinates lifecycle, due items, confirmation and advancement. */
public final class RecurrenceService {
    private final RecurringRepository repository;
    public RecurrenceService(RecurringRepository repository){if(repository==null)throw new IllegalArgumentException("Repository required");this.repository=repository;}
    public long create(String description,long amount,String type,String category,String frequency,int interval,String start,String end){
        if(!validTransactionFields(description,amount,type,category)||!RecurrenceValidator.VALID.equals(RecurrenceValidator.validate(frequency,interval,start,end)))return -1;
        String now=String.valueOf(System.currentTimeMillis());return repository.create(new RecurringSchedule(0,description.trim(),amount,type,category,frequency,interval,start,end,start,RecurringSchedule.ACTIVE,now,now));
    }
    public boolean edit(RecurringSchedule schedule){
        if(schedule==null||!validTransactionFields(schedule.getDescription(),schedule.getAmount(),schedule.getType(),schedule.getCategory())||!RecurrenceValidator.VALID.equals(RecurrenceValidator.validate(schedule.getFrequency(),schedule.getInterval(),schedule.getStartDate(),schedule.getEndDate())))return false;
        RecurringSchedule old=repository.get(schedule.getId());return old!=null&&!RecurringSchedule.DELETED.equals(old.getStatus())&&repository.update(schedule);
    }
    public boolean pause(long id){RecurringSchedule s=repository.get(id);return s!=null&&RecurringSchedule.ACTIVE.equals(s.getStatus())&&repository.setStatus(id,RecurringSchedule.PAUSED);}
    public boolean resume(long id){RecurringSchedule s=repository.get(id);if(s==null||!RecurringSchedule.PAUSED.equals(s.getStatus()))return false;LocalDate start=LocalDate.parse(s.getStartDate()), due=LocalDate.parse(s.getNextDueDate());while(due.isBefore(LocalDate.now()))due=RecurrenceValidator.nextDue(start,due,s.getFrequency(),s.getInterval());return repository.update(copy(s,RecurringSchedule.ACTIVE,due.toString()));}
    public boolean delete(long id){RecurringSchedule s=repository.get(id);return s!=null&&!RecurringSchedule.DELETED.equals(s.getStatus())&&repository.setStatus(id,RecurringSchedule.DELETED);}
    public ArrayList<RecurringSchedule> getSchedules(){return repository.getAll();}
    public ArrayList<RecurringOccurrence> getOccurrences(long id){return repository.getOccurrences(id);}
    public boolean isDue(RecurringSchedule s,LocalDate today){return s!=null&&RecurringSchedule.ACTIVE.equals(s.getStatus())&&today!=null&&!LocalDate.parse(s.getNextDueDate()).isAfter(today)&&withinEnd(s,LocalDate.parse(s.getNextDueDate()));}
    public long confirm(long id,LocalDate date){if(date==null)return -1;RecurringOccurrence prior=repository.getOccurrence(id,date.toString());if(prior!=null&&RecurringOccurrence.CONFIRMED.equals(prior.getState()))return prior.getResultingTransactionId()==null?-1:prior.getResultingTransactionId();RecurringSchedule s=repository.get(id);if(s==null||!isDue(s,LocalDate.now())||!date.toString().equals(s.getNextDueDate())||date.isAfter(LocalDate.now()))return -1;LocalDate next=RecurrenceValidator.nextDue(LocalDate.parse(s.getStartDate()),date,s.getFrequency(),s.getInterval());return repository.confirm(id,date.toString(),next.toString());}
    public boolean skip(long id,LocalDate date){RecurringSchedule s=repository.get(id);if(s==null||date==null||!isDue(s,LocalDate.now())||!date.toString().equals(s.getNextDueDate()))return false;LocalDate next=RecurrenceValidator.nextDue(LocalDate.parse(s.getStartDate()),date,s.getFrequency(),s.getInterval());return repository.skip(id,date.toString(),next.toString());}
    private boolean withinEnd(RecurringSchedule s,LocalDate date){return RecurrenceValidator.isWithinEndDate(date,s.getEndDate()==null?null:LocalDate.parse(s.getEndDate()));}
    private RecurringSchedule copy(RecurringSchedule s,String status,String due){return new RecurringSchedule(s.getId(),s.getDescription(),s.getAmount(),s.getType(),s.getCategory(),s.getFrequency(),s.getInterval(),s.getStartDate(),s.getEndDate(),due,status,s.getCreatedAt(),String.valueOf(System.currentTimeMillis()));}
    private boolean validTransactionFields(String description,long amount,String type,String category){
        if(description==null||description.trim().isEmpty()||amount<=0||category==null)return false;
        if("INCOME".equals(type))return category.equals("Salary")||category.equals("Bonus")||category.equals("Investment")||category.equals("Other income");
        if("EXPENSE".equals(type))return category.equals("Food")||category.equals("Transportation")||category.equals("Shopping")||category.equals("Entertainment")||category.equals("Bills")||category.equals("Healthcare")||category.equals("Education")||category.equals("Other expenses");
        return false;
    }
}
