package com.example.carlog.alarms;

public class CarLogAlarm {
    public String id;
    public String title;
    public long eventDateMillis;
    public String carId;
    public String type;
    public long triggerMillis;
    public long createdAt;

    public CarLogAlarm() {}

    public CarLogAlarm(String id, String title, long eventDateMillis, String carId, String type,
                       long triggerMillis, long createdAt) {
        this.id = id;
        this.title = title;
        this.eventDateMillis = eventDateMillis;
        this.carId = carId;
        this.type = type;
        this.triggerMillis = triggerMillis;
        this.createdAt = createdAt;
    }
}
