package com.example.carlog;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class LoginActivity extends AppCompatActivity implements View.OnClickListener {

    TextInputEditText etEmail, etPassword;
    CheckBox rememberMe;
    Button loginButton, signupButton;
    private FirebaseAuth mAuth;

    SharedPreferences sp;
    SharedPreferences.Editor editor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etEmail = findViewById(R.id.email);
        etPassword = findViewById(R.id.password);
        rememberMe = findViewById(R.id.rememberMe);
        loginButton = findViewById(R.id.loginButton);
        signupButton = findViewById(R.id.signupButton);

        mAuth = FirebaseAuth.getInstance();

        loginButton.setOnClickListener(this);
        signupButton.setOnClickListener(this);

        sp = getSharedPreferences("users", MODE_PRIVATE);
        editor = sp.edit();
    }

    @Override
    public void onClick(View v) {
        if (v == loginButton) {
            loginUser();
        } else if (v == signupButton) {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (sp.getBoolean("isChecked", false) == true) {
            // Check if user is signed in (non-null) and update UI accordingly.
            FirebaseUser currentUser = mAuth.getCurrentUser();
            if (currentUser != null) {
                updateUI(currentUser);
            }
        }
    }

    private void updateUI(FirebaseUser user) {
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        startActivity(intent);
    }

    private void loginUser() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            etEmail.setError("אנא הכנס אימייל");
            return;
        }

        if (TextUtils.isEmpty(password)) {
            etPassword.setError("אנא הכנס סיסמה");
            return;
        }

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, new com.google.android.gms.tasks.OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull com.google.android.gms.tasks.Task<AuthResult> task) {
                        if (task.isSuccessful()) {
                            FirebaseUser user = mAuth.getCurrentUser();
                            Toast.makeText(LoginActivity.this, "התחברת בהצלחה", Toast.LENGTH_SHORT).show();

                            // rememberMe
                            if (rememberMe.isChecked()) {
                                editor.putString("email", email);
                                editor.putString("password", password);
                                editor.putBoolean("isChecked", true);
                                editor.apply();
                            } else {
                                // If not checked, clear saved data
                                editor.remove("email");
                                editor.remove("password");
                                editor.remove("isChecked");
                                editor.apply();
                            }
                            updateUI(user);
                        } else {
                            Toast.makeText(LoginActivity.this, "התחברות נכשלה: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                        }
                    }
                });
    }
}
