package com.example.carlog;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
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

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class CarsFragment extends Fragment {

    private final List<Car> carsList = new ArrayList<>();
    private CarsAdapter adapter;

    private DatabaseReference ref;
    private FirebaseAuth auth;

    private ValueEventListener carsListener;

    public CarsFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_car_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ListView lvCars = view.findViewById(R.id.lvCars);

        Context ctx = view.getContext();
        adapter = new CarsAdapter(ctx, carsList);
        lvCars.setAdapter(adapter);

        auth = FirebaseAuth.getInstance();
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) return;

        ref = FirebaseDatabase.getInstance()
                .getReference("cars")
                .child(user.getUid());

        carsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                carsList.clear();

                for (DataSnapshot carSnap : snapshot.getChildren()) {
                    Car car = carSnap.getValue(Car.class);
                    if (car != null) {
                        carsList.add(car);
                    }
                }

                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (!isAdded()) return;

                Toast.makeText(requireContext(),
                        "שגיאה בטעינת הרכבים",
                        Toast.LENGTH_SHORT).show();
            }
        };

        ref.addValueEventListener(carsListener);

        lvCars.setOnItemClickListener((parent, view1, position, id) -> {
            if (position < 0 || position >= carsList.size()) return;

            Car selectedCar = carsList.get(position);
            if (getActivity() == null) return;

            Intent intent = new Intent(getActivity(), CarActivity.class);
            intent.putExtra("carId", selectedCar.id);
            startActivity(intent);
        });

        lvCars.setOnItemLongClickListener((parent, view12, position, id) -> {
            if (position < 0 || position >= carsList.size()) return true;

            Car car = carsList.get(position);

            String[] options = {"שנה שם רכב", "מחק רכב"};

            new AlertDialog.Builder(requireContext())
                    .setTitle(car.nickname)
                    .setItems(options, (dialog, which) -> {
                        if (which == 0) {
                            showEditNameDialog(car);
                        } else if (which == 1) {
                            showDeleteDialog(car);
                        }
                    })
                    .show();

            return true;
        });
    }

    private void showEditNameDialog(Car car) {
        if (!isAdded() || ref == null) return;

        EditText input = new EditText(requireContext());
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setText(car.nickname);

        new AlertDialog.Builder(requireContext())
                .setTitle("שינוי שם הרכב")
                .setView(input)
                .setPositiveButton("שמור", (dialog, which) -> {
                    String newName = input.getText().toString().trim();

                    if (newName.isEmpty()) {
                        Toast.makeText(requireContext(),
                                "השם לא יכול להיות ריק",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    updateCarName(car, newName);
                })
                .setNegativeButton("ביטול", null)
                .show();
    }

    private void updateCarName(Car car, String newName) {
        if (ref == null || car.id == null) return;

        ref.child(car.id).child("nickname")
                .setValue(newName)
                .addOnSuccessListener(unused -> {
                    if (!isAdded()) return;

                    Toast.makeText(requireContext(),
                            "שם הרכב עודכן",
                            Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;

                    Toast.makeText(requireContext(),
                            "שגיאה בעדכון השם",
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void showDeleteDialog(Car car) {
        if (!isAdded() || ref == null) return;

        new AlertDialog.Builder(requireContext())
                .setTitle("מחיקת רכב")
                .setMessage("האם למחוק את הרכב \"" + car.nickname + "\"?\nהפעולה אינה ניתנת לביטול.")
                .setPositiveButton("מחק", (dialog, which) -> deleteCar(car))
                .setNegativeButton("ביטול", null)
                .show();
    }

    private void deleteCar(Car car) {
        if (ref == null || car.id == null) return;

        ref.child(car.id).removeValue()
                .addOnSuccessListener(unused -> {
                    if (!isAdded()) return;

                    Toast.makeText(requireContext(),
                            "הרכב נמחק",
                            Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;

                    Toast.makeText(requireContext(),
                            "שגיאה במחיקת הרכב",
                            Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public void onStop() {
        super.onStop();
        if (ref != null && carsListener != null) {
            ref.removeEventListener(carsListener);
        }
    }
}