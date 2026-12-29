package com.example.carlog;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.carlog.alarms.CarLogAlarmManager;
import com.example.carlog.api.VehicleApiService;
import com.example.carlog.api.YearCallback;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class CarActivity extends AppCompatActivity {

    private TextView tvCarName, tvCarPlate, tvCarYear;
    private TextView tvTestDate, tvInsuranceDate;
    private MaterialButton btnShowCarDetails;
    private BottomNavigationView bottomNav;
    private TextView tvTestRemaining, tvInsuranceRemaining;
    private LinearLayout cardTest, cardInsurance;

    private String currentPlate;
    private String currentCarId;

    private DatabaseReference carRef;

    private long currentInsuranceDateMillis = 0L;

    private String openSection;  //alarm

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_car);

        initViews();

        currentCarId = getIntent().getStringExtra("carId");
        if (currentCarId == null || currentCarId.trim().isEmpty()) {
            Toast.makeText(this, "שגיאה בטעינת רכב", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        openSection = getIntent().getStringExtra("openSection");

        loadCarFromFirebase();

        btnShowCarDetails.setOnClickListener(v -> {
            if (currentPlate == null || currentPlate.trim().isEmpty()) {
                Toast.makeText(this, "אין מספר רישוי", Toast.LENGTH_SHORT).show();
                return;
            }

            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, CarDetailsFragment.newInstance(currentPlate))
                    .addToBackStack(null)
                    .commit();
        });

        cardInsurance.setOnClickListener(v -> showInsuranceDatePicker());
        tvInsuranceDate.setOnClickListener(v -> showInsuranceDatePicker());
    }

    private void initViews() {
        tvCarName = findViewById(R.id.tvCarName);
        tvCarPlate = findViewById(R.id.tvCarPlate);
        tvCarYear = findViewById(R.id.tvCarYear);

        tvTestDate = findViewById(R.id.tvTestDate);
        tvInsuranceDate = findViewById(R.id.tvInsuranceDate);

        btnShowCarDetails = findViewById(R.id.btnShowCarDetails);
        bottomNav = findViewById(R.id.bottomNav);
        tvTestRemaining = findViewById(R.id.tvTestRemaining);
        tvInsuranceRemaining = findViewById(R.id.tvInsuranceRemaining);
        cardTest = findViewById(R.id.cardTest);
        cardInsurance = findViewById(R.id.cardInsurance);
    }

    private void loadCarFromFirebase() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "משתמש לא מחובר", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String userId = user.getUid();

        carRef = FirebaseDatabase.getInstance()
                .getReference("cars")
                .child(userId)
                .child(currentCarId);

        carRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Car car = snapshot.getValue(Car.class);
                if (car == null) {
                    Toast.makeText(CarActivity.this, "רכב לא נמצא", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }

                tvCarName.setText(car.nickname);
                tvCarPlate.setText(car.licensePlate);
                currentPlate = car.licensePlate;

                tvTestDate.setText(formatDate(car.testDate));

                currentInsuranceDateMillis = car.insuranceDate;
                tvInsuranceDate.setText(formatDate(currentInsuranceDateMillis));

                fetchCarYearFromApi(car.licensePlate);

                applyStatus(car.testDate, tvTestDate, tvTestRemaining, cardTest);
                applyStatus(currentInsuranceDateMillis, tvInsuranceDate, tvInsuranceRemaining, cardInsurance);

                setupBottomNavigation();
                handleOpenSection(openSection);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(CarActivity.this, "שגיאה בטעינת נתוני רכב", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showInsuranceDatePicker() {
        if (carRef == null) {
            Toast.makeText(this, "שגיאה: אין גישה לרכב", Toast.LENGTH_SHORT).show();
            return;
        }

        Calendar cal = Calendar.getInstance();
        if (currentInsuranceDateMillis > 0) {
            cal.setTimeInMillis(currentInsuranceDateMillis);
        }

        int year = cal.get(Calendar.YEAR);
        int month = cal.get(Calendar.MONTH);
        int day = cal.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog dp = new DatePickerDialog(
                this,
                (view, y, m, d) -> {
                    Calendar picked = Calendar.getInstance();
                    picked.set(Calendar.YEAR, y);
                    picked.set(Calendar.MONTH, m);
                    picked.set(Calendar.DAY_OF_MONTH, d);
                    picked.set(Calendar.HOUR_OF_DAY, 0);
                    picked.set(Calendar.MINUTE, 0);
                    picked.set(Calendar.SECOND, 0);
                    picked.set(Calendar.MILLISECOND, 0);

                    long newMillis = picked.getTimeInMillis();

                    carRef.child("insuranceDate").setValue(newMillis)
                            .addOnSuccessListener(unused -> {
                                currentInsuranceDateMillis = newMillis;

                                tvInsuranceDate.setText(formatDate(newMillis));
                                applyStatus(newMillis, tvInsuranceDate, tvInsuranceRemaining, cardInsurance);

                                CarLogAlarmManager alarms = new CarLogAlarmManager(this);
                                String alarmId = "insurance_" + currentCarId;

                                alarms.upsertDayBeforeAlarm(
                                        alarmId,
                                        "ביטוח לרכב - " + tvCarName.getText().toString(),
                                        newMillis,
                                        "insurance",
                                        currentCarId
                                );

                                Toast.makeText(this, "תאריך הביטוח עודכן", Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(this, "שגיאה בעדכון הביטוח", Toast.LENGTH_SHORT).show()
                            );
                },
                year, month, day
        );

        dp.show();
    }

    private String formatDate(long millis) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
        return sdf.format(new Date(millis));
    }

    private void setupBottomNavigation() {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, TreatmentsFragment.newInstance(currentCarId))
                .commit();

        bottomNav.setOnItemSelectedListener(item -> {
            Fragment f;

            if (item.getItemId() == R.id.nav_services) {
                f = TreatmentsFragment.newInstance(currentCarId);
            } else if (item.getItemId() == R.id.nav_fuel) {
                f = FuelFragment.newInstance(currentCarId);
            } else if (item.getItemId() == R.id.nav_expenses) {
                f = ExpensesFragment.newInstance(currentCarId);
            } else {
                return false;
            }

            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, f)
                    .commit();

            return true;
        });

        bottomNav.setSelectedItemId(R.id.nav_services);
    }

    private long daysBetween(long futureMillis) {
        long now = System.currentTimeMillis();
        return (futureMillis - now) / (1000L * 60 * 60 * 24);
    }

    private void applyStatus(long targetDate,
                             TextView tvDate,
                             TextView tvRemaining,
                             LinearLayout card) {

        long daysLeft = daysBetween(targetDate);

        tvRemaining.setCompoundDrawablesWithIntrinsicBounds(null, null, null, null);

        if (daysLeft < 0) {
            tvRemaining.setText("פג תוקף");
            tvRemaining.setTextColor(getColor(R.color.status_red));
            tvRemaining.setCompoundDrawablesWithIntrinsicBounds(getDrawable(R.drawable.ic_warning), null, null, null);

        } else if (daysLeft <= 30) {
            tvRemaining.setText("נותרו " + daysLeft + " ימים");
            tvRemaining.setTextColor(getColor(R.color.status_orange));
            tvRemaining.setCompoundDrawablesWithIntrinsicBounds(getDrawable(R.drawable.ic_warning), null, null, null);

        } else {
            tvRemaining.setText("נותרו " + daysLeft + " ימים");
            tvRemaining.setTextColor(getColor(R.color.status_green));
        }

        tvRemaining.setCompoundDrawablePadding(12);
    }

    private void fetchCarYearFromApi(String licensePlate) {
        VehicleApiService.getInstance()
                .fetchVehicleYearByNumber(licensePlate, new YearCallback() {
                    @Override
                    public void onSuccess(int year) {
                        runOnUiThread(() -> tvCarYear.setText(String.valueOf(year)));
                    }

                    @Override
                    public void onError(String error) {
                        runOnUiThread(() -> tvCarYear.setText("—"));
                    }
                });
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);

        openSection = intent.getStringExtra("openSection");
        String newCarId = intent.getStringExtra("carId");

        if (newCarId != null && !newCarId.equals(currentCarId)) {
            currentCarId = newCarId;
            loadCarFromFirebase();
            return;
        }

        handleOpenSection(openSection);
    }

    private void handleOpenSection(String section) {
        if (section == null) return;

        switch (section) {
            case "service":
                bottomNav.setSelectedItemId(R.id.nav_services);
                break;

            case "fuel":
                bottomNav.setSelectedItemId(R.id.nav_fuel);
                break;

            case "expenses":
                bottomNav.setSelectedItemId(R.id.nav_expenses);
                break;

            case "insurance":
                showInsuranceDatePicker();
                Toast.makeText(this, "תזכורת ביטוח - מחר", Toast.LENGTH_SHORT).show();
                break;

            case "test":
                cardTest.requestFocus();
                Toast.makeText(this, "תזכורת טסט - מחר", Toast.LENGTH_SHORT).show();
                break;
        }
    }
}
