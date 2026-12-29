package com.example.carlog;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.carlog.alarms.CarLogAlarm;
import com.example.carlog.alarms.CarLogAlarmManager;
import com.example.carlog.api.ApiDateUtils;
import com.example.carlog.api.VehicleApiService;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.Calendar;

public class AddCarFragment extends Fragment implements View.OnClickListener {

    TextInputEditText etCarNickname, etLicensePlate;
    Button btnInsuranceDate, btnSaveCar;

    Calendar insuranceCalendar;

    FirebaseDatabase database;
    DatabaseReference carsRef;
    FirebaseAuth mAuth;

    public AddCarFragment() {}

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_add_car, container, false);

        etCarNickname = view.findViewById(R.id.etCarNickname);
        etLicensePlate = view.findViewById(R.id.etLicensePlate);
        btnInsuranceDate = view.findViewById(R.id.btnInsuranceDate);
        btnSaveCar = view.findViewById(R.id.btnSaveCar);

        insuranceCalendar = Calendar.getInstance();

        mAuth = FirebaseAuth.getInstance();
        database = FirebaseDatabase.getInstance();
        carsRef = FirebaseDatabase.getInstance()
                .getReference("cars")
                .child(mAuth.getCurrentUser().getUid());

        btnInsuranceDate.setOnClickListener(this);
        btnSaveCar.setOnClickListener(this);


        return view;
    }

    @Override
    public void onClick(View v) {
        if (v == btnInsuranceDate) {
            showDatePicker(insuranceCalendar, btnInsuranceDate);
        } else if (v == btnSaveCar) {
            saveCar();
        }
    }

    private void showDatePicker(Calendar calendar, Button btn) {
        DatePickerDialog dialog = new DatePickerDialog(
                requireContext(),
                (view, year, month, day) -> {
                    calendar.set(year, month, day);
                    btn.setText(day + "/" + (month + 1) + "/" + year);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        dialog.show();
    }

    private void saveCar() {
        String nickname = etCarNickname.getText().toString().trim();
        String plate = etLicensePlate.getText().toString().trim();

        if (nickname.isEmpty()) {
            etCarNickname.setError("אנא הכנס כינוי");
            return;
        }
        if (plate.isEmpty()) {
            etLicensePlate.setError("אנא הכנס מספר רכב");
            return;
        }

        btnSaveCar.setEnabled(false);
        btnSaveCar.setText("טוען פרטי רכב מהמדינה...");

        VehicleApiService.getInstance()
                .fetchLicenseExpiryAndManufacturerByNumber(plate, new com.example.carlog.api.VehicleMetaCallback() {
                    @Override
                    public void onSuccess(String expiryIso, String manufacturer) {
                        long testMillis = ApiDateUtils.isoToMillis(expiryIso);

                        if (testMillis == 0) {
                            onError("תאריך טסט לא תקין מה-API");
                            return;
                        }

                        String id = carsRef.push().getKey();
                        if (id == null) {
                            onError("שגיאה ביצירת מזהה לרכב");
                            return;
                        }

                        Car car = new Car(
                                nickname,
                                plate,
                                insuranceCalendar.getTimeInMillis(),
                                testMillis,
                                id,
                                manufacturer
                        );

                        carsRef.child(id).setValue(car)
                                .addOnSuccessListener(unused -> {
                                    if (!isAdded()) return;
                                    requireActivity().runOnUiThread(() -> {
                                        Toast.makeText(getContext(), "הרכב נשמר בהצלחה", Toast.LENGTH_SHORT).show();
                                        goToHome();
                                    });

                                    CarLogAlarmManager am = new CarLogAlarmManager(requireContext());

                                    String insuranceAlarmId = "insurance_" + id;
                                    String testAlarmId = "test_" + id;

                                    am.upsertDayBeforeAlarm(
                                            insuranceAlarmId,
                                            "ביטוח לרכב - " + nickname,
                                            insuranceCalendar.getTimeInMillis(),
                                            "insurance",
                                            id
                                    );

                                    am.upsertDayBeforeAlarm(
                                            testAlarmId,
                                            "טסט לרכב - " + nickname,
                                            testMillis,
                                            "test",
                                            id
                                    );

                                })
                                .addOnFailureListener(e -> onError("שגיאה בשמירה ל-Firebase"));
                    }

                    @Override
                    public void onError(String error) {
                        if (!isAdded()) return;
                        requireActivity().runOnUiThread(() -> {
                            btnSaveCar.setEnabled(true);
                            btnSaveCar.setText("שמור רכב");
                            Toast.makeText(getContext(), error, Toast.LENGTH_LONG).show();
                        });
                    }
                });

    }

    private void goToHome() {
        btnSaveCar.setEnabled(true);
        btnSaveCar.setText("שמור רכב");

        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainerView, new CarsFragment())
                .commit();
    }
}
