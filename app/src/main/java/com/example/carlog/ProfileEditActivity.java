package com.example.carlog;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

public class ProfileEditActivity extends AppCompatActivity implements View.OnClickListener {

    TextInputEditText etUsername;

    RadioGroup rgReminderTime;
    RadioButton rbMorning, rbNoon, rbEvening;

    Button btnSaveProfile;

    FirebaseAuth mAuth;
    DatabaseReference userRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile_edit);

        etUsername = findViewById(R.id.etUsername);

        rgReminderTime = findViewById(R.id.rgReminderTime);
        rbMorning = findViewById(R.id.rbMorning);
        rbNoon = findViewById(R.id.rbNoon);
        rbEvening = findViewById(R.id.rbEvening);

        btnSaveProfile = findViewById(R.id.btnSaveProfile);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser user = mAuth.getCurrentUser();

        if (user == null) {
            finish();
            return;
        }

        userRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(user.getUid());

        loadExistingData();

        btnSaveProfile.setOnClickListener(this);
    }

    @Override
    public void onClick(View v) {
        String username = etUsername.getText() != null ? etUsername.getText().toString().trim() : "";

        if (TextUtils.isEmpty(username)) {
            etUsername.setError("אנא הכנס שם משתמש");
            return;
        }

        // reminderTime: "morning" / "noon" / "evening"
        String reminderTime = "morning";
        int checkedId = rgReminderTime.getCheckedRadioButtonId();
        if (checkedId == R.id.rbNoon) {
            reminderTime = "noon";
        } else if (checkedId == R.id.rbEvening) {
            reminderTime = "evening";
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("username", username);
        updates.put("reminderTime", reminderTime);

        userRef.updateChildren(updates)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "הפרופיל נשמר", Toast.LENGTH_SHORT).show();
                    //startActivity(new Intent(this, MainActivity.class));
                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "שגיאה בשמירה", Toast.LENGTH_SHORT).show()
                );
    }

    private void loadExistingData() {
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) return;

                String username = snapshot.child("username").getValue(String.class);
                String reminderTime = snapshot.child("reminderTime").getValue(String.class);

                if (username != null) {
                    etUsername.setText(username);
                }

                if (reminderTime == null) reminderTime = "morning";

                switch (reminderTime) {
                    case "noon":
                        rbNoon.setChecked(true);
                        break;
                    case "evening":
                        rbEvening.setChecked(true);
                        break;
                    default:
                        rbMorning.setChecked(true);
                        break;
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ProfileEditActivity.this,
                        "שגיאה בטעינת הפרופיל", Toast.LENGTH_SHORT).show();
            }
        });
    }

}
