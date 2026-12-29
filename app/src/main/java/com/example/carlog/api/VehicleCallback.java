package com.example.carlog.api;

public interface VehicleCallback {
    void onSuccess(VehicleInfo vehicle);
    void onError(String errorMessage);
}
