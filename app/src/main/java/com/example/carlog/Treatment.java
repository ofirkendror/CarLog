package com.example.carlog;

import java.io.Serializable;

public class Treatment implements Serializable {
    public String id;
    public String title;
    public long dateMillis;
    public double price;

    public Treatment() {}

    public Treatment(String id, String title, long dateMillis, double price) {
        this.id = id;
        this.title = title;
        this.dateMillis = dateMillis;
        this.price = price;
    }
}
