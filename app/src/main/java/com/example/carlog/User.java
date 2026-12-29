package com.example.carlog;

public class User {
    public String uid;
    public String email;
    public String username;
    public String reminderTime;

    public User() {}

    public User(String uid, String email, String username, String reminderTime) {
        this.uid = uid;
        this.email = email;
        this.username = username;
        this.reminderTime = reminderTime;
    }
}
