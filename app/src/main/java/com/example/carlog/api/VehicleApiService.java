package com.example.carlog.api;

import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class VehicleApiService {

    private static final String TAG = "VehicleApiService";

    private static final String BASE_URL =
            "https://data.gov.il/api/3/action/datastore_search" +
                    "?resource_id=053cea08-09bc-40ec-8f7a-156f0677aff3&q=";

    private static VehicleApiService instance;
    private final OkHttpClient client;
    private final Gson gson;

    private VehicleApiService() {
        client = new OkHttpClient();
        gson = new Gson();
    }

    public static VehicleApiService getInstance() {
        if (instance == null) {
            instance = new VehicleApiService();
        }
        return instance;
    }

    public void fetchVehicleByNumber(String carNumber, VehicleCallback callback) {

        Request request = new Request.Builder()
                .url(BASE_URL + carNumber)
                .build();

        new Thread(() -> {
            try {
                Response response = client.newCall(request).execute();

                if (!response.isSuccessful() || response.body() == null) {
                    callback.onError("שגיאה בתקשורת עם השרת");
                    return;
                }

                String json = response.body().string();
                Log.d(TAG, json);

                JsonObject root = gson.fromJson(json, JsonObject.class);
                JsonArray records = root
                        .getAsJsonObject("result")
                        .getAsJsonArray("records");

                if (records.size() == 0) {
                    callback.onError("לא נמצא רכב עם מספר זה");
                    return;
                }

                VehicleInfo vehicle = parseVehicle(
                        records.get(0).getAsJsonObject()
                );

                callback.onSuccess(vehicle);

            } catch (Exception e) {
                Log.e(TAG, "API error", e);
                callback.onError("שגיאה בטעינת נתונים");
            }
        }).start();
    }

    private VehicleInfo parseVehicle(JsonObject r) {
        VehicleInfo v = new VehicleInfo();

        v.carNumber = r.get("mispar_rechev").getAsInt();
        v.manufacturer = getString(r, "tozeret_nm");
        v.model = getString(r, "degem_nm");
        v.year = r.get("shnat_yitzur").getAsInt();
        v.color = getString(r, "tzeva_rechev");
        v.fuelType = getString(r, "sug_delek_nm");
        v.engineModel = getString(r, "degem_manoa");
        v.ownership = getString(r, "baalut");
        v.commercialName = getString(r, "kinuy_mishari");

        v.lastTestDate = getString(r, "mivchan_acharon_dt");
        v.licenseExpiryDate = getString(r, "tokef_dt");

        return v;
    }

    private String getString(JsonObject o, String key) {
        return o.has(key) && !o.get(key).isJsonNull()
                ? o.get(key).getAsString()
                : "";
    }

    public void fetchVehicleYearByNumber(String carNumber, YearCallback callback) {

        String url = BASE_URL + carNumber;

        Request request = new Request.Builder()
                .url(url)
                .build();

        new Thread(() -> {
            try {
                Response response = client.newCall(request).execute();

                if (!response.isSuccessful()) {
                    callback.onError("שגיאה בתקשורת עם השרת");
                    return;
                }

                String json = response.body().string();

                JsonObject root = gson.fromJson(json, JsonObject.class);
                JsonArray records = root
                        .getAsJsonObject("result")
                        .getAsJsonArray("records");

                if (records.size() == 0) {
                    callback.onError("לא נמצא רכב");
                    return;
                }

                JsonObject r = records.get(0).getAsJsonObject();

                int year = r.get("shnat_yitzur").getAsInt();

                callback.onSuccess(year);

            } catch (Exception e) {
                callback.onError("שגיאה בשליפת שנת ייצור");
            }
        }).start();
    }

    public void fetchLicenseExpiryAndManufacturerByNumber(String carNumber, VehicleMetaCallback callback) {

        Request request = new Request.Builder()
                .url(BASE_URL + carNumber)
                .build();

        new Thread(() -> {
            try {
                Response response = client.newCall(request).execute();

                if (!response.isSuccessful() || response.body() == null) {
                    callback.onError("שגיאה בתקשורת עם השרת");
                    return;
                }

                String json = response.body().string();

                JsonObject root = gson.fromJson(json, JsonObject.class);
                JsonArray records = root
                        .getAsJsonObject("result")
                        .getAsJsonArray("records");

                if (records.size() == 0) {
                    callback.onError("לא נמצא רכב");
                    return;
                }

                JsonObject r = records.get(0).getAsJsonObject();

                String expiry = getString(r, "tokef_dt");
                if (expiry.isEmpty()) {
                    callback.onError("לא נמצא תאריך תוקף רישוי");
                    return;
                }

                String manufacturer = getString(r, "tozeret_nm");
                if (manufacturer.isEmpty()) {
                    callback.onError("לא נמצאה חברת רכב");
                    return;
                }

                callback.onSuccess(expiry, manufacturer);

            } catch (Exception e) {
                callback.onError("שגיאה בשליפת נתוני הרכב");
            }
        }).start();
    }


}