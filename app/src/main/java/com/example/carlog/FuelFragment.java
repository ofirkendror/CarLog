package com.example.carlog;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

// MPAndroidChart
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Description;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Locale;

public class FuelFragment extends Fragment {

    private static final String ARG_CAR_ID = "car_id";

    private String carId;

    // Views
    private View chartContainer;
    private TextView tvAvgConsumption;
    private ListView listFuelings;
    private LineChart chartFuel;

    private FloatingActionButton fabAddFueling;
    private FloatingActionButton fabToggleView;

    private MaterialButton btnStartDate;
    private MaterialButton btnEndDate;

    // Data
    private final ArrayList<Fueling> allItems = new ArrayList<>();
    private final ArrayList<Fueling> items = new ArrayList<>();
    private FuelingsAdapter adapter;

    private DatabaseReference fuelingsRef;

    private final SimpleDateFormat df = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());

    private boolean isChartMode = false;

    // Date filter
    private long filterStartMillis = 0L;
    private long filterEndMillis = Long.MAX_VALUE;

    public static FuelFragment newInstance(String carId) {
        FuelFragment f = new FuelFragment();
        Bundle b = new Bundle();
        b.putString(ARG_CAR_ID, carId);
        f.setArguments(b);
        return f;
    }

    public FuelFragment() {}

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View v = inflater.inflate(R.layout.fragment_fuel, container, false);

        // Args
        carId = getArguments() != null ? getArguments().getString(ARG_CAR_ID, "") : "";
        if (carId == null) carId = "";
        carId = carId.trim();

        // Views
        chartContainer = v.findViewById(R.id.chartContainer);
        tvAvgConsumption = v.findViewById(R.id.tvAvgConsumption);
        listFuelings = v.findViewById(R.id.listFuelings);
        chartFuel = v.findViewById(R.id.chartFuel);

        fabAddFueling = v.findViewById(R.id.fabAddFueling);
        fabToggleView = v.findViewById(R.id.fabToggleView);

        // Date range buttons (must exist in XML)
        btnStartDate = v.findViewById(R.id.btnStartDate);
        btnEndDate = v.findViewById(R.id.btnEndDate);

        if (carId.isEmpty()) {
            Toast.makeText(getContext(), "שגיאה: לא התקבל מזהה רכב", Toast.LENGTH_LONG).show();
            return v;
        }

        adapter = new FuelingsAdapter(requireContext(), items);
        listFuelings.setAdapter(adapter);

        setupChart();

        // Firebase ref
        String uid = FirebaseAuth.getInstance().getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getUid()
                : "";

        if (uid.isEmpty()) {
            Toast.makeText(getContext(), "שגיאה: לא מחובר משתמש", Toast.LENGTH_LONG).show();
            return v;
        }

        fuelingsRef = FirebaseDatabase.getInstance()
                .getReference("cars")
                .child(uid)
                .child(carId)
                .child("fuelings");

        fuelingsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                allItems.clear();
                for (DataSnapshot child : snapshot.getChildren()) {
                    Fueling f = child.getValue(Fueling.class);
                    if (f != null) {
                        if (f.id == null || f.id.isEmpty()) f.id = child.getKey();
                        allItems.add(f);
                    }
                }

                Collections.sort(allItems, (a, b) -> {
                    long da = a != null ? a.dateMillis : 0;
                    long db = b != null ? b.dateMillis : 0;

                    if (da == 0 && db == 0) {
                        return Integer.compare(a.odometer, b.odometer);
                    }
                    if (da == 0) return 1;
                    if (db == 0) return -1;
                    return Long.compare(da, db);
                });

                applyDateFilterAndRefresh();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (isAdded()) {
                    Toast.makeText(getContext(), "שגיאה בטעינת תדלוקים", Toast.LENGTH_SHORT).show();
                }
            }
        });

        // Actions
        fabAddFueling.setOnClickListener(v1 -> openAddEditDialog(null));

        fabToggleView.setOnClickListener(v12 -> {
            isChartMode = !isChartMode;
            applyViewMode(isChartMode);
        });

        listFuelings.setOnItemClickListener((parent, view, position, id) -> {
            Fueling f = items.get(position);
            openAddEditDialog(f);
        });

        listFuelings.setOnItemLongClickListener((parent, view, position, id) -> {
            Fueling f = items.get(position);
            confirmDelete(f);
            return true;
        });

        // Date range pickers
        if (btnStartDate != null) {
            btnStartDate.setOnClickListener(view -> pickDate(true));
            btnStartDate.setOnLongClickListener(view -> {
                resetDateFilter();
                return true;
            });
        }

        if (btnEndDate != null) {
            btnEndDate.setOnClickListener(view -> pickDate(false));
            btnEndDate.setOnLongClickListener(view -> {
                resetDateFilter();
                return true;
            });
        }

        // Initial mode: list
        applyViewMode(false);

        return v;
    }

    private void applyViewMode(boolean chartMode) {
        if (chartMode) {
            listFuelings.setVisibility(View.GONE);
            chartContainer.setVisibility(View.VISIBLE);
            fabToggleView.setImageResource(R.drawable.ic_list);
        } else {
            listFuelings.setVisibility(View.VISIBLE);
            chartContainer.setVisibility(View.GONE);
            fabToggleView.setImageResource(R.drawable.ic_graph);
        }
    }

    private void setupChart() {
        if (chartFuel == null) return;

        chartFuel.setNoDataText("אין מספיק נתונים לגרף");
        chartFuel.setTouchEnabled(true);
        chartFuel.setPinchZoom(true);
        chartFuel.setDragEnabled(true);
        chartFuel.setScaleEnabled(true);

        Description d = new Description();
        d.setText("");
        chartFuel.setDescription(d);

        chartFuel.getLegend().setEnabled(false);

        XAxis xAxis = chartFuel.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setDrawGridLines(false);
        xAxis.setTextSize(11f);

        YAxis left = chartFuel.getAxisLeft();
        left.setDrawGridLines(true);
        left.setTextSize(11f);

        YAxis right = chartFuel.getAxisRight();
        right.setEnabled(false);
    }

    private void applyDateFilterAndRefresh() {
        items.clear();

        for (Fueling f : allItems) {
            if (f == null) continue;
            long d = f.dateMillis;

            if (d <= 0) {
                if (filterStartMillis == 0L && filterEndMillis == Long.MAX_VALUE) {
                    items.add(f);
                }
                continue;
            }

            if (d >= filterStartMillis && d <= filterEndMillis) {
                items.add(f);
            }
        }

        adapter.notifyDataSetChanged();
        updateAverageConsumptionKmPerLiter();
        updateChart();
    }

    private void resetDateFilter() {
        filterStartMillis = 0L;
        filterEndMillis = Long.MAX_VALUE;

        if (btnStartDate != null) btnStartDate.setText("מתאריך");
        if (btnEndDate != null) btnEndDate.setText("עד תאריך");

        applyDateFilterAndRefresh();
        Toast.makeText(getContext(), "הטווח אופס", Toast.LENGTH_SHORT).show();
    }

    private void pickDate(boolean isStart) {
        Calendar cal = Calendar.getInstance();

        long current = isStart ? filterStartMillis : filterEndMillis;
        if (current > 0 && current < Long.MAX_VALUE) {
            cal.setTimeInMillis(current);
        }

        new DatePickerDialog(
                requireContext(),
                (dp, y, m, d) -> {
                    if (isStart) {
                        Calendar start = Calendar.getInstance();
                        start.set(y, m, d, 0, 0, 0);
                        start.set(Calendar.MILLISECOND, 0);
                        filterStartMillis = start.getTimeInMillis();
                        if (btnStartDate != null) btnStartDate.setText("" + df.format(filterStartMillis));
                    } else {
                        Calendar end = Calendar.getInstance();
                        end.set(y, m, d, 23, 59, 59);
                        end.set(Calendar.MILLISECOND, 999);
                        filterEndMillis = end.getTimeInMillis();
                        if (btnEndDate != null) btnEndDate.setText("" + df.format(filterEndMillis));
                    }

                    if (filterStartMillis > filterEndMillis) {
                        long t = filterStartMillis;
                        filterStartMillis = filterEndMillis;
                        filterEndMillis = t;

                        if (btnStartDate != null) btnStartDate.setText("מתאריך: " + df.format(filterStartMillis));
                        if (btnEndDate != null) btnEndDate.setText("עד תאריך: " + df.format(filterEndMillis));
                    }

                    applyDateFilterAndRefresh();
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
        ).show();
    }


    private void updateChart() {
        if (chartFuel == null) return;

        if (items.size() < 2) {
            chartFuel.clear();
            chartFuel.invalidate();
            return;
        }

        ArrayList<Entry> entries = new ArrayList<>();
        ArrayList<String> labels = new ArrayList<>();

        int pointIndex = 0;

        double sumY = 0.0;
        int countY = 0;

        for (int i = 1; i < items.size(); i++) {
            Fueling prev = items.get(i - 1);
            Fueling cur = items.get(i);

            if (prev == null || cur == null) continue;
            if (prev.odometer <= 0 || cur.odometer <= 0) continue;
            if (cur.liters <= 0) continue;

            int kmDiff = cur.odometer - prev.odometer;
            if (kmDiff <= 0) continue;

            float kmPerLiter = (float) (kmDiff / cur.liters);

            entries.add(new Entry(pointIndex, kmPerLiter));

            String label = (cur.dateMillis > 0)
                    ? df.format(cur.dateMillis)
                    : ("תדלוק " + (i + 1));
            labels.add(label);

            sumY += kmPerLiter;
            countY++;

            pointIndex++;
        }

        if (entries.isEmpty()) {
            chartFuel.clear();
            chartFuel.invalidate();
            return;
        }

        //main line
        int primary = ContextCompat.getColor(requireContext(), R.color.blue_primary);

        LineDataSet ds = new LineDataSet(entries, "צריכה");
        ds.setColor(primary);
        ds.setCircleColor(primary);
        ds.setLineWidth(2f);
        ds.setCircleRadius(3.5f);
        ds.setDrawValues(false);
        ds.setMode(LineDataSet.Mode.CUBIC_BEZIER);

        //avg line
        float avg = (countY > 0) ? (float) (sumY / countY) : 0f;

        float startX = entries.get(0).getX();
        float endX = entries.get(entries.size() - 1).getX();

        ArrayList<Entry> avgEntries = new ArrayList<>();
        avgEntries.add(new Entry(startX, avg));
        avgEntries.add(new Entry(endX, avg));

        int avgColor = ContextCompat.getColor(requireContext(), android.R.color.holo_orange_dark);

        LineDataSet avgDs = new LineDataSet(avgEntries, "ממוצע");
        avgDs.setColor(avgColor);
        avgDs.setLineWidth(2f);
        avgDs.setDrawCircles(false);
        avgDs.setDrawValues(false);
        avgDs.setHighlightEnabled(false);
        avgDs.enableDashedLine(12f, 8f, 0f);
        avgDs.setMode(LineDataSet.Mode.LINEAR);

        ArrayList<ILineDataSet> dataSets = new ArrayList<>();
        dataSets.add(ds);
        dataSets.add(avgDs);

        chartFuel.setData(new LineData(dataSets));

        XAxis xAxis = chartFuel.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        xAxis.setLabelRotationAngle(-35f);
        xAxis.setGranularity(1f);

        chartFuel.getData().notifyDataChanged();
        chartFuel.notifyDataSetChanged();
        chartFuel.invalidate();
        chartFuel.animateX(400);
    }


    private void updateAverageConsumptionKmPerLiter() {
        if (items.size() < 2) {
            tvAvgConsumption.setText("צריכה ממוצעת: —");
            return;
        }

        int totalKm = 0;
        double totalLiters = 0;

        for (int i = 1; i < items.size(); i++) {
            Fueling prev = items.get(i - 1);
            Fueling cur = items.get(i);

            if (prev == null || cur == null) continue;
            if (prev.odometer <= 0 || cur.odometer <= 0) continue;
            if (cur.liters <= 0) continue;

            int kmDiff = cur.odometer - prev.odometer;
            if (kmDiff <= 0) continue;

            totalKm += kmDiff;
            totalLiters += cur.liters;
        }

        if (totalKm <= 0 || totalLiters <= 0) {
            tvAvgConsumption.setText("צריכה ממוצעת: —");
            return;
        }

        double kmPerLiter = totalKm / totalLiters;
        tvAvgConsumption.setText(
                String.format(Locale.getDefault(), "צריכה ממוצעת: %.2f ק״מ / ל׳", kmPerLiter)
        );
    }

    private void confirmDelete(Fueling f) {
        new AlertDialog.Builder(requireContext())
                .setTitle("מחיקת תדלוק")
                .setMessage("למחוק את התדלוק הזה?")
                .setPositiveButton("מחק", (d, w) -> deleteFueling(f))
                .setNegativeButton("ביטול", null)
                .show();
    }

    private void deleteFueling(Fueling f) {
        if (f == null || f.id == null || f.id.isEmpty()) return;

        fuelingsRef.child(f.id).removeValue()
                .addOnSuccessListener(unused -> {
                    if (isAdded()) Toast.makeText(getContext(), "נמחק", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) Toast.makeText(getContext(), "שגיאה במחיקה", Toast.LENGTH_SHORT).show();
                });
    }

    private void openAddEditDialog(@Nullable Fueling existing) {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_fueling, null);

        EditText etDate = dialogView.findViewById(R.id.etFuelDate);
        EditText etOdo = dialogView.findViewById(R.id.etFuelOdo);
        EditText etLiters = dialogView.findViewById(R.id.etFuelLiters);
        EditText etPrice = dialogView.findViewById(R.id.etFuelPrice);

        etOdo.setInputType(InputType.TYPE_CLASS_NUMBER);
        etLiters.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etPrice.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        final Calendar cal = Calendar.getInstance();
        final long[] chosenDate = new long[]{0};

        if (existing != null) {
            if (existing.dateMillis > 0) {
                chosenDate[0] = existing.dateMillis;
                cal.setTimeInMillis(existing.dateMillis);
                etDate.setText(df.format(existing.dateMillis));
            }
            etOdo.setText(existing.odometer > 0 ? String.valueOf(existing.odometer) : "");
            etLiters.setText(existing.liters > 0 ? String.valueOf(existing.liters) : "");
            etPrice.setText(existing.price > 0 ? String.valueOf(existing.price) : "");
        }

        etDate.setFocusable(false);
        etDate.setClickable(true);
        etDate.setOnClickListener(v -> {
            new DatePickerDialog(
                    requireContext(),
                    (dp, y, m, d) -> {
                        Calendar c = Calendar.getInstance();
                        c.set(y, m, d, 0, 0, 0);
                        c.set(Calendar.MILLISECOND, 0);
                        chosenDate[0] = c.getTimeInMillis();
                        etDate.setText(df.format(chosenDate[0]));
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
            ).show();
        });

        new AlertDialog.Builder(requireContext())
                .setTitle(existing == null ? "הוספת תדלוק" : "עריכת תדלוק")
                .setView(dialogView)
                .setPositiveButton("שמור", (d, w) -> {
                    int odo = parseInt(etOdo.getText().toString().trim());
                    double liters = parseDouble(etLiters.getText().toString().trim());
                    double price = parseDouble(etPrice.getText().toString().trim());

                    if (chosenDate[0] <= 0) {
                        Toast.makeText(getContext(), "אנא בחר תאריך", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (odo <= 0) {
                        Toast.makeText(getContext(), "אנא הזן ק\"מ תקין", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (liters <= 0) {
                        Toast.makeText(getContext(), "אנא הזן ליטרים תקין", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String id = (existing != null && existing.id != null && !existing.id.isEmpty())
                            ? existing.id
                            : fuelingsRef.push().getKey();

                    if (id == null) {
                        Toast.makeText(getContext(), "שגיאה ביצירת מזהה", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Fueling f = new Fueling(id, chosenDate[0], odo, liters, price);
                    fuelingsRef.child(id).setValue(f);
                })
                .setNegativeButton("ביטול", null)
                .show();
    }

    private int parseInt(String s) {
        try { return s.isEmpty() ? 0 : Integer.parseInt(s); }
        catch (Exception e) { return 0; }
    }

    private double parseDouble(String s) {
        try { return s.isEmpty() ? 0 : Double.parseDouble(s.replace(",", ".")); }
        catch (Exception e) { return 0; }
    }
}
