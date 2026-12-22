package com.example.pocketflow.model;

public class Transaction {
    private long id;
    private String description;
    private long amount;
    private String type;
    private String category;
    private String date;

    public Transaction(long id, String description, long amount, String type, String category, String date) {
        this.id = id;
        this.description = description;
        this.amount = amount;
        this.type = type;
        this.category = category;
        this.date = date;
    }
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getDescription() { return description; }
    public long getAmount() { return amount; }
    public String getType() { return type; }
    public String getCategory() { return category; }
    public String getDate() { return date; }
}
