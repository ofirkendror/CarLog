package com.example.carlog;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Description;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.utils.ColorTemplate;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class ExpensesFragment extends Fragment {

    private static final String ARG_CAR_ID = "car_id";

    private String carId;

    // Top sums
    private TextView tvTotalExpenses;
    private TextView tvMonthExpenses;

    // Content
    private ListView listExpenses;
    private View pieContainer;
    private PieChart chartExpensesPie;

    // FABs
    private FloatingActionButton fabAddExpense;
    private FloatingActionButton fabToggleExpensesView;
    private boolean isPieMode = false;

    // Date range filter (like Fuel)
    private MaterialButton btnStartDate, btnEndDate;
    private long filterStartMillis = 0L;
    private long filterEndMillis = Long.MAX_VALUE;

    // Data
    private final ArrayList<Expense> allItems = new ArrayList<>(); // all from DB
    private final ArrayList<Expense> items = new ArrayList<>();    // shown after filter
    private ExpensesAdapter adapter;

    private DatabaseReference expensesRef;

    private final SimpleDateFormat df = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());

    // Expense types (dropdown)
    private static final String[] EXPENSE_TYPES = new String[]{
            "דוח", "כביש אגרה", "ליסינג", "חניה", "טסט", "ביטוח", "מוסך/טיפול", "שטיפה", "אחר"
    };

    public static ExpensesFragment newInstance(String carId) {
        ExpensesFragment f = new ExpensesFragment();
        Bundle b = new Bundle();
        b.putString(ARG_CAR_ID, carId);
        f.setArguments(b);
        return f;
    }

    public ExpensesFragment() {}

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View v = inflater.inflate(R.layout.fragment_expenses, container, false);

        carId = getArguments() != null ? getArguments().getString(ARG_CAR_ID, "") : "";
        if (carId == null) carId = "";
        carId = carId.trim();

        tvTotalExpenses = v.findViewById(R.id.tvTotalExpenses);
        tvMonthExpenses = v.findViewById(R.id.tvMonthExpenses);

        listExpenses = v.findViewById(R.id.listExpenses);
        pieContainer = v.findViewById(R.id.pieContainer);
        chartExpensesPie = v.findViewById(R.id.chartExpensesPie);

        fabAddExpense = v.findViewById(R.id.fabAddExpense);
        fabToggleExpensesView = v.findViewById(R.id.fabToggleExpensesView);

        btnStartDate = v.findViewById(R.id.btnStartDate);
        btnEndDate = v.findViewById(R.id.btnEndDate);

        if (carId.isEmpty()) {
            Toast.makeText(getContext(), "שגיאה: לא התקבל מזהה רכב", Toast.LENGTH_LONG).show();
            return v;
        }

        adapter = new ExpensesAdapter(requireContext(), items);
        listExpenses.setAdapter(adapter);

        setupPieChart();
        applyViewMode(false);

        // Date range listeners
        if (btnStartDate != null) {
            btnStartDate.setOnClickListener(view -> pickDate(true));
            btnStartDate.setOnLongClickListener(view -> { resetDateFilter(); return true; });
        }
        if (btnEndDate != null) {
            btnEndDate.setOnClickListener(view -> pickDate(false));
            btnEndDate.setOnLongClickListener(view -> { resetDateFilter(); return true; });
        }

        // Firebase ref
        String uid = FirebaseAuth.getInstance().getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getUid()
                : "";

        if (uid.isEmpty()) {
            Toast.makeText(getContext(), "שגיאה: לא מחובר משתמש", Toast.LENGTH_LONG).show();
            return v;
        }

        expensesRef = FirebaseDatabase.getInstance()
                .getReference("cars")
                .child(uid)
                .child(carId)
                .child("expenses");

        expensesRef.addValueEventListener(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                allItems.clear();

                for (DataSnapshot child : snapshot.getChildren()) {
                    Expense e = child.getValue(Expense.class);
                    if (e != null) {
                        if (e.id == null || e.id.isEmpty()) e.id = child.getKey();
                        allItems.add(e);
                    }
                }

                // newest first
                Collections.sort(allItems, (a, b) -> Long.compare(b.dateMillis, a.dateMillis));

                applyDateFilterAndRefresh();
            }

            @Override public void onCancelled(@NonNull DatabaseError error) {
                if (isAdded()) Toast.makeText(getContext(), "שגיאה בטעינת הוצאות", Toast.LENGTH_SHORT).show();
            }
        });

        // Add
        fabAddExpense.setOnClickListener(v1 -> openAddEditDialog(null));

        // Toggle list/pie
        if (fabToggleExpensesView != null) {
            fabToggleExpensesView.setOnClickListener(v12 -> {
                isPieMode = !isPieMode;
                applyViewMode(isPieMode);
            });
        }

        // Edit / delete
        listExpenses.setOnItemClickListener((parent, view, position, id) -> {
            Expense e = items.get(position);
            openAddEditDialog(e);
        });

        listExpenses.setOnItemLongClickListener((parent, view, position, id) -> {
            Expense e = items.get(position);
            confirmDelete(e);
            return true;
        });

        return v;
    }

    private void applyViewMode(boolean pieMode) {
        if (pieMode) {
            listExpenses.setVisibility(View.GONE);
            pieContainer.setVisibility(View.VISIBLE);
            if (fabToggleExpensesView != null) fabToggleExpensesView.setImageResource(R.drawable.ic_list);
        } else {
            listExpenses.setVisibility(View.VISIBLE);
            pieContainer.setVisibility(View.GONE);
            if (fabToggleExpensesView != null) fabToggleExpensesView.setImageResource(R.drawable.ic_pie);
        }
    }

    // ---------------- Date range filter ----------------

    private void pickDate(boolean isStart) {
        Calendar c = Calendar.getInstance();
        long current = isStart ? filterStartMillis : filterEndMillis;
        if (current > 0 && current < Long.MAX_VALUE) c.setTimeInMillis(current);

        new DatePickerDialog(
                requireContext(),
                (dp, y, m, d) -> {
                    if (isStart) {
                        Calendar start = Calendar.getInstance();
                        start.set(y, m, d, 0, 0, 0);
                        start.set(Calendar.MILLISECOND, 0);
                        filterStartMillis = start.getTimeInMillis();
                        if (btnStartDate != null) btnStartDate.setText(df.format(filterStartMillis));
                    } else {
                        Calendar end = Calendar.getInstance();
                        end.set(y, m, d, 23, 59, 59);
                        end.set(Calendar.MILLISECOND, 999);
                        filterEndMillis = end.getTimeInMillis();
                        if (btnEndDate != null) btnEndDate.setText(df.format(filterEndMillis));
                    }

                    // fix reversed range
                    if (filterStartMillis > filterEndMillis) {
                        long t = filterStartMillis;
                        filterStartMillis = filterEndMillis;
                        filterEndMillis = t;

                        if (btnStartDate != null) btnStartDate.setText(df.format(filterStartMillis));
                        if (btnEndDate != null) btnEndDate.setText( df.format(filterEndMillis));
                    }

                    applyDateFilterAndRefresh();
                },
                c.get(Calendar.YEAR),
                c.get(Calendar.MONTH),
                c.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    private void resetDateFilter() {
        filterStartMillis = 0L;
        filterEndMillis = Long.MAX_VALUE;
        if (btnStartDate != null) btnStartDate.setText("מתאריך");
        if (btnEndDate != null) btnEndDate.setText("עד תאריך");
        applyDateFilterAndRefresh();
        Toast.makeText(getContext(), "הטווח אופס", Toast.LENGTH_SHORT).show();
    }

    private void applyDateFilterAndRefresh() {
        items.clear();

        for (Expense e : allItems) {
            if (e == null) continue;
            long d = e.dateMillis;

            if (d <= 0) {
                if (filterStartMillis == 0L && filterEndMillis == Long.MAX_VALUE) {
                    items.add(e);
                }
                continue;
            }

            if (d >= filterStartMillis && d <= filterEndMillis) {
                items.add(e);
            }
        }

        adapter.notifyDataSetChanged();
        updateSums();
        updatePieChart();
    }

    // ---------------- Sums ----------------

    private void updateSums() {
        double total = 0.0;
        double monthTotal = 0.0;

        Calendar now = Calendar.getInstance();
        int curYear = now.get(Calendar.YEAR);
        int curMonth = now.get(Calendar.MONTH);

        for (Expense e : items) {
            if (e == null || e.price <= 0) continue;

            total += e.price;

            if (e.dateMillis > 0) {
                Calendar c = Calendar.getInstance();
                c.setTimeInMillis(e.dateMillis);
                if (c.get(Calendar.YEAR) == curYear && c.get(Calendar.MONTH) == curMonth) {
                    monthTotal += e.price;
                }
            }
        }

        tvTotalExpenses.setText("סה״כ: " + (int) total + " ₪");
        tvMonthExpenses.setText("החודש: " + (int) monthTotal + " ₪");
    }

    // ---------------- Pie chart (percent + amount) ----------------

    private void setupPieChart() {
        if (chartExpensesPie == null) return;

        chartExpensesPie.setNoDataText("אין מספיק נתונים לגרף");

        // Full pie (no hole)
        chartExpensesPie.setDrawHoleEnabled(false);

        chartExpensesPie.setRotationEnabled(true);
        chartExpensesPie.setHighlightPerTapEnabled(true);

        Description d = new Description();
        d.setText("");
        chartExpensesPie.setDescription(d);

        chartExpensesPie.getLegend().setEnabled(true);
        chartExpensesPie.setEntryLabelTextSize(12f);
    }

    private void updatePieChart() {
        if (chartExpensesPie == null) return;

        // Keep insertion order stable (nice legend)
        Map<String, Double> sumsByType = new LinkedHashMap<>();
        double total = 0.0;

        for (Expense e : items) {
            if (e == null || e.price <= 0) continue;

            String type = safe(e.type).trim();
            if (type.isEmpty()) type = "אחר";

            double prev = sumsByType.containsKey(type) ? sumsByType.get(type) : 0.0;
            sumsByType.put(type, prev + e.price);
            total += e.price;
        }

        if (total <= 0.0 || sumsByType.isEmpty()) {
            chartExpensesPie.clear();
            chartExpensesPie.invalidate();
            return;
        }

        ArrayList<PieEntry> entries = new ArrayList<>();
        for (Map.Entry<String, Double> kv : sumsByType.entrySet()) {
            entries.add(new PieEntry(kv.getValue().floatValue(), kv.getKey()));
        }

        PieDataSet ds = new PieDataSet(entries, "");
        ds.setSliceSpace(2f);
        ds.setValueTextSize(12f);
        ds.setColors(ColorTemplate.MATERIAL_COLORS);

        // Values formatter: "xx.x%  ₪amount"
        final double totalFinal = total;
        PieData data = new PieData(ds);
        data.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                double percent = (totalFinal > 0) ? (value / totalFinal) * 100.0 : 0.0;
                return String.format(Locale.getDefault(), "%.1f%%  ₪%d", percent, Math.round(value));
            }
        });

        chartExpensesPie.setData(data);
        chartExpensesPie.invalidate();
        chartExpensesPie.animateY(450);
    }

    // ---------------- CRUD ----------------

    private void confirmDelete(Expense e) {
        new AlertDialog.Builder(requireContext())
                .setTitle("מחיקת הוצאה")
                .setMessage("למחוק את \"" + safe(e.title) + "\"?")
                .setPositiveButton("מחק", (d, w) -> deleteExpense(e))
                .setNegativeButton("ביטול", null)
                .show();
    }

    private void deleteExpense(Expense e) {
        if (e == null || e.id == null || e.id.isEmpty()) return;

        expensesRef.child(e.id).removeValue()
                .addOnSuccessListener(unused -> {
                    if (isAdded()) Toast.makeText(getContext(), "נמחק", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(err -> {
                    if (isAdded()) Toast.makeText(getContext(), "שגיאה במחיקה", Toast.LENGTH_SHORT).show();
                });
    }

    private void openAddEditDialog(@Nullable Expense existing) {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_expense, null);

        EditText etTitle = dialogView.findViewById(R.id.etExpenseTitle);
        EditText etDate  = dialogView.findViewById(R.id.etExpenseDate);
        EditText etPrice = dialogView.findViewById(R.id.etExpensePrice);
        MaterialAutoCompleteTextView etType = dialogView.findViewById(R.id.etExpenseType);

        // Price input
        etPrice.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        // Dropdown adapter (THIS makes selection work)
        ArrayAdapter<String> typesAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_dropdown_item_1line,
                EXPENSE_TYPES
        );
        etType.setAdapter(typesAdapter);
        etType.setThreshold(0);
        etType.setOnClickListener(v -> etType.showDropDown());
        etType.setOnFocusChangeListener((v, hasFocus) -> { if (hasFocus) etType.showDropDown(); });

        final Calendar cal = Calendar.getInstance();
        final long[] chosenDate = new long[]{0};

        if (existing != null) {
            etTitle.setText(safe(existing.title));
            etPrice.setText(existing.price > 0 ? String.valueOf(existing.price) : "");

            String t = safe(existing.type).trim();
            if (t.isEmpty()) t = "אחר";
            etType.setText(t, false);

            if (existing.dateMillis > 0) {
                chosenDate[0] = existing.dateMillis;
                cal.setTimeInMillis(existing.dateMillis);
                etDate.setText(df.format(existing.dateMillis));
            }
        } else {
            etType.setText("אחר", false);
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

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle(existing == null ? "הוספת הוצאה" : "עריכת הוצאה")
                .setView(dialogView)
                .setPositiveButton("שמור", null)
                .setNegativeButton("ביטול", null)
                .create();

        dialog.setOnShowListener(dlg -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            if (title.isEmpty()) {
                Toast.makeText(getContext(), "חובה להזין שם הוצאה", Toast.LENGTH_SHORT).show();
                return;
            }

            double price = parseDouble(etPrice.getText().toString().trim());
            if (price <= 0) {
                Toast.makeText(getContext(), "אנא הזן מחיר תקין", Toast.LENGTH_SHORT).show();
                return;
            }

            String type = etType.getText() != null ? etType.getText().toString().trim() : "";
            if (type.isEmpty()) type = "אחר";

            String id = (existing != null && existing.id != null && !existing.id.isEmpty())
                    ? existing.id
                    : expensesRef.push().getKey();

            if (id == null) {
                Toast.makeText(getContext(), "שגיאה ביצירת מזהה", Toast.LENGTH_SHORT).show();
                return;
            }

            Expense e = new Expense(id, title, type, chosenDate[0], price);

            expensesRef.child(id).setValue(e);
            dialog.dismiss();
        }));

        dialog.show();
    }

    // ---------------- Utils ----------------

    private String safe(String s) { return s == null ? "" : s; }

    private double parseDouble(String s) {
        try { return s.isEmpty() ? 0 : Double.parseDouble(s.replace(",", ".")); }
        catch (Exception e) { return 0; }
    }
}