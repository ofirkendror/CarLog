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
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.carlog.alarms.CarLogAlarmManager;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class TreatmentsFragment extends Fragment {

    private static final String ARG_CAR_ID = "car_id";

    private String carId;

    private ListView listTreatments;
    private FloatingActionButton fabAddTreatment;

    private final ArrayList<Treatment> treatmentsList = new ArrayList<>();
    private TreatmentsAdapter adapter;

    private DatabaseReference treatmentsRef;

    private final SimpleDateFormat df = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());

    public static TreatmentsFragment newInstance(String carId) {
        TreatmentsFragment f = new TreatmentsFragment();
        Bundle b = new Bundle();
        b.putString(ARG_CAR_ID, carId);
        f.setArguments(b);
        return f;
    }

    public TreatmentsFragment() {}

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View v = inflater.inflate(R.layout.fragment_treatments, container, false);

        carId = getArguments() != null ? getArguments().getString(ARG_CAR_ID, "") : "";
        if (carId == null) carId = "";

        listTreatments = v.findViewById(R.id.listTreatments);
        fabAddTreatment = v.findViewById(R.id.fabAddTreatment);

        adapter = new TreatmentsAdapter(requireContext(), treatmentsList);
        listTreatments.setAdapter(adapter);

        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        treatmentsRef = FirebaseDatabase.getInstance()
                .getReference("cars")
                .child(uid)
                .child(carId)
                .child("treatments");

        treatmentsRef.addValueEventListener(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                treatmentsList.clear();
                for (DataSnapshot child : snapshot.getChildren()) {
                    Treatment t = child.getValue(Treatment.class);
                    if (t != null) {
                        if (t.id == null || t.id.isEmpty()) t.id = child.getKey();
                        treatmentsList.add(t);
                    }
                }
                adapter.notifyDataSetChanged();
            }

            @Override public void onCancelled(@NonNull DatabaseError error) {
                if (isAdded()) Toast.makeText(getContext(), "שגיאה בטעינת טיפולים", Toast.LENGTH_SHORT).show();
            }
        });

        // adding
        fabAddTreatment.setOnClickListener(v1 -> openAddEditDialog(null));

        // edit on click
        listTreatments.setOnItemClickListener((parent, view, position, id) -> {
            Treatment t = treatmentsList.get(position);
            openAddEditDialog(t);
        });

        // delete long click
        listTreatments.setOnItemLongClickListener((parent, view, position, id) -> {
            Treatment t = treatmentsList.get(position);
            confirmDelete(t);
            return true;
        });

        return v;
    }

    private void confirmDelete(Treatment t) {
        new AlertDialog.Builder(requireContext())
                .setTitle("מחיקת טיפול")
                .setMessage("למחוק את \"" + safe(t.title) + "\"?")
                .setPositiveButton("מחק", (d, w) -> deleteTreatment(t))
                .setNegativeButton("ביטול", null)
                .show();
    }

    private void deleteTreatment(Treatment t) {
        if (t == null || t.id == null || t.id.isEmpty()) return;

        String alarmId = buildServiceAlarmId(t.id);

        treatmentsRef.child(t.id).removeValue()
                .addOnSuccessListener(unused -> {
                    new CarLogAlarmManager(requireContext()).deleteAlarm(alarmId);

                    if (isAdded()) Toast.makeText(getContext(), "נמחק", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) Toast.makeText(getContext(), "שגיאה במחיקה", Toast.LENGTH_SHORT).show();
                });
    }

    private void openAddEditDialog(@Nullable Treatment existing) {
        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_add_treatment, null);

        EditText etTitle = dialogView.findViewById(R.id.etTreatmentTitle);
        EditText etDate  = dialogView.findViewById(R.id.etTreatmentDate);
        EditText etPrice = dialogView.findViewById(R.id.etTreatmentPrice);

        etPrice.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        final Calendar cal = Calendar.getInstance();
        final long[] chosenDate = new long[]{0};

        if (existing != null) {
            etTitle.setText(safe(existing.title));
            etPrice.setText(existing.price > 0 ? String.valueOf((int) existing.price) : "");
            if (existing.dateMillis > 0) {
                chosenDate[0] = existing.dateMillis;
                cal.setTimeInMillis(existing.dateMillis);
                etDate.setText(df.format(existing.dateMillis));
            }
        }

        // date picker
        etDate.setFocusable(false);
        etDate.setClickable(true);
        etDate.setOnClickListener(v -> {
            new DatePickerDialog(
                    requireContext(),
                    (dp, year, month, day) -> {
                        Calendar c = Calendar.getInstance();
                        c.set(year, month, day, 0, 0, 0);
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
                .setTitle(existing == null ? "הוספת טיפול" : "עריכת טיפול")
                .setView(dialogView)
                .setPositiveButton("שמור", (d, w) -> {
                    String title = etTitle.getText().toString().trim();
                    if (title.isEmpty()) {
                        Toast.makeText(getContext(), "חובה להזין שם טיפול", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    double price = parseDouble(etPrice.getText().toString().trim());

                    String id = (existing != null && existing.id != null && !existing.id.isEmpty())
                            ? existing.id
                            : treatmentsRef.push().getKey();

                    if (id == null) {
                        Toast.makeText(getContext(), "שגיאה ביצירת מזהה", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Treatment t = new Treatment(id, title, chosenDate[0], price);

                    treatmentsRef.child(id).setValue(t)
                            .addOnSuccessListener(unused -> {
                                if (!isAdded()) return;

                                CarLogAlarmManager alarms = new CarLogAlarmManager(requireContext());
                                String alarmId = buildServiceAlarmId(t.id);

                                if (t.dateMillis > System.currentTimeMillis()) {
                                    alarms.upsertDayBeforeAlarm(
                                            alarmId,
                                            "טיפול מחר: " + t.title,
                                            t.dateMillis,
                                            "service",
                                            carId
                                    );
                                } else {
                                    alarms.deleteAlarm(alarmId);
                                }
                            })
                            .addOnFailureListener(e -> {
                                if (isAdded()) Toast.makeText(getContext(), "שגיאה בשמירה", Toast.LENGTH_SHORT).show();
                            });
                })
                .setNegativeButton("ביטול", null)
                .show();
    }

    private String buildServiceAlarmId(String treatmentId) {
        return "service_" + carId + "_" + treatmentId;
    }

    private String safe(String s) { return s == null ? "" : s; }

    private double parseDouble(String s) {
        try { return s.isEmpty() ? 0 : Double.parseDouble(s); }
        catch (Exception e) { return 0; }
    }
}
