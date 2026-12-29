package com.example.carlog;

import java.io.Serializable;

public class Expense implements Serializable {
    public String id;
    public String title;
    public String type;
    public long dateMillis;
    public double price;

    public Expense() {}

    public Expense(String id, String title, String type, long dateMillis, double price) {
        this.id = id;
        this.title = title;
        this.type = type;
        this.dateMillis = dateMillis;
        this.price = price;
    }
}
