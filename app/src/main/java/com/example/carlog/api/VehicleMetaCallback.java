package com.example.carlog.api;

public interface VehicleMetaCallback {
    void onSuccess(String expiryIso, String manufacturer);
    void onError(String error);
}
