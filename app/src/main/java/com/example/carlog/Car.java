package com.example.carlog;

import java.io.Serializable;

public class Car implements Serializable {
    public String id;
    public String nickname;
    public String licensePlate;
    public long insuranceDate;
    public long testDate;
    public String manufacturer;

    public Car() {}

    public Car(String nickname, String licensePlate, long insuranceDate, long testDate, String id, String manufacturer) {
        this.nickname = nickname;
        this.licensePlate = licensePlate;
        this.insuranceDate = insuranceDate;
        this.testDate = testDate;
        this.id = id;
        this.manufacturer = manufacturer;
    }
}
