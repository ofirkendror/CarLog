package com.example.carlog;

import java.io.Serializable;

public class Fueling implements Serializable {
    public String id;
    public long dateMillis;
    public int odometer;
    public double liters;
    public double price;

    public Fueling() {}

    public Fueling(String id, long dateMillis, int odometer, double liters, double price) {
        this.id = id;
        this.dateMillis = dateMillis;
        this.odometer = odometer;
        this.liters = liters;
        this.price = price;
    }
}
