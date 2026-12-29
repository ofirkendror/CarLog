package com.example.carlog;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.*;
import com.google.firebase.database.*;

public class SettingsFragment extends Fragment {

    TextView tvUsername, tvEmail, tvReminderTime;
    MaterialButton btnEditProfile, btnLogout;

    FirebaseAuth mAuth;
    DatabaseReference userRef;
    ValueEventListener userListener;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        tvUsername = view.findViewById(R.id.tvUsername);
        tvEmail = view.findViewById(R.id.tvEmail);
        tvReminderTime = view.findViewById(R.id.tvReminderTime);

        btnEditProfile = view.findViewById(R.id.btnEditProfile);
        btnLogout = view.findViewById(R.id.btnLogout);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser user = mAuth.getCurrentUser();

        if (user == null) {
            goToLogin();
            return view;
        }

        userRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(user.getUid());

        userListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                String username = snapshot.child("username").getValue(String.class);
                String email = snapshot.child("email").getValue(String.class);
                String reminderTime = snapshot.child("reminderTime").getValue(String.class);

                tvUsername.setText(username != null ? username : "");
                tvEmail.setText(email != null ? email : "");
                tvReminderTime.setText(getReminderTimeText(reminderTime));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (isAdded()) {
                    Toast.makeText(getContext(), "שגיאה בטעינה: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        };

        btnEditProfile.setOnClickListener(v ->
                startActivity(new Intent(getActivity(), ProfileEditActivity.class)));

        btnLogout.setOnClickListener(v -> logout());

        return view;
    }

    @Override
    public void onStart() {
        super.onStart();
        if (userRef != null && userListener != null) {
            userRef.addValueEventListener(userListener);
        }
    }

    @Override
    public void onStop() {
        super.onStop();
        if (userRef != null && userListener != null) {
            userRef.removeEventListener(userListener);
        }
    }

    private String getReminderTimeText(String value) {
        if (value == null) return "לא הוגדר";

        switch (value) {
            case "morning":
                return "בוקר";
            case "noon":
                return "צהריים";
            case "evening":
                return "ערב";
            default:
                return "לא הוגדר";
        }
    }

    private void logout() {
        if (userRef != null && userListener != null) {
            userRef.removeEventListener(userListener);
        }
        mAuth.signOut();
        goToLogin();
    }

    private void goToLogin() {
        if (getActivity() == null) return;

        Intent i = new Intent(getActivity(), LoginActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
    }
}
