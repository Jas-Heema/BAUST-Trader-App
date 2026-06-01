package com.example.bausttrader;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail, etPassword;
    private ProgressBar progressBar;
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private static final String TAG = "LoginActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        
        if (auth.getCurrentUser() != null) {
            redirectUser(auth.getCurrentUser().getEmail(), auth.getCurrentUser().getUid());
            return;
        }

        setContentView(R.layout.activity_login);

        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        progressBar = findViewById(R.id.progress_bar);
        MaterialButton btnLogin = findViewById(R.id.btn_login);

        btnLogin.setOnClickListener(v -> loginUser());

        findViewById(R.id.tv_signup_link).setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, SignupActivity.class));
        });

        findViewById(R.id.tv_admin_login).setOnClickListener(v -> showAdminLoginDialog());
    }

    private void showAdminLoginDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Admin Access");
        builder.setMessage("Enter the secret password to manage BAUST TRADER");
        
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_admin_login, null);
        EditText etAdminPass = view.findViewById(R.id.et_admin_password);
        builder.setView(view);

        builder.setPositiveButton("Login", (dialog, which) -> {
            String pass = etAdminPass.getText().toString().trim();
            if ("admin123".equals(pass)) {
                loginAsAdmin();
            } else {
                Toast.makeText(this, "Incorrect Secret Password. Try: admin123", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void loginAsAdmin() {
        progressBar.setVisibility(View.VISIBLE);
        String adminEmail = "admin@gmail.com";
        String adminPass = "admin123";

        auth.signInWithEmailAndPassword(adminEmail, adminPass)
                .addOnSuccessListener(authResult -> {
                    progressBar.setVisibility(View.GONE);
                    redirectUser(adminEmail, authResult.getUser().getUid());
                })
                .addOnFailureListener(e -> {
                    String msg = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
                    Log.e(TAG, "Admin login failed: " + msg);
                    
                    if (msg.contains("no user record") || msg.contains("user-not-found")) {
                        // Account doesn't exist, create it automatically
                        auth.createUserWithEmailAndPassword(adminEmail, adminPass)
                                .addOnSuccessListener(result -> {
                                    progressBar.setVisibility(View.GONE);
                                    redirectUser(adminEmail, result.getUser().getUid());
                                })
                                .addOnFailureListener(err -> {
                                    progressBar.setVisibility(View.GONE);
                                    Toast.makeText(this, "Admin Setup Failed: " + err.getMessage(), Toast.LENGTH_SHORT).show();
                                });
                    } else if (e instanceof FirebaseAuthInvalidCredentialsException || msg.contains("password") || msg.contains("credential") || msg.contains("incorrect")) {
                        // Password mismatch for existing admin@gmail.com account
                        progressBar.setVisibility(View.GONE);
                        showAdminResetGuidance();
                    } else {
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(this, "Admin Auth Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void showAdminResetGuidance() {
        new AlertDialog.Builder(this)
                .setTitle("Admin Setup Required")
                .setMessage("The account 'admin@gmail.com' already exists in Firebase with a different password (likely created via Sign Up).\n\n" +
                        "To fix this:\n1. Open Firebase Console\n2. Go to Authentication\n3. Delete 'admin@gmail.com'\n4. Try this Admin Login again to complete setup.")
                .setPositiveButton("I Understand", null)
                .setIcon(android.R.drawable.ic_dialog_info)
                .show();
    }

    private void loginUser() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        // Shortcut: If they type admin credentials manually
        if ("admin@gmail.com".equalsIgnoreCase(email) && "admin123".equals(password)) {
            loginAsAdmin();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    progressBar.setVisibility(View.GONE);
                    redirectUser(email, authResult.getUser().getUid());
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(LoginActivity.this, "Login Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void redirectUser(String email, String uid) {
        if ("admin@gmail.com".equalsIgnoreCase(email)) {
            Map<String, Object> adminData = new HashMap<>();
            adminData.put("role", "admin");
            adminData.put("username", "admin");
            adminData.put("email", email);
            adminData.put("userId", uid);
            adminData.put("fullName", "BAUST Admin");
            adminData.put("blocked", false);
            
            db.collection("users").document(uid).set(adminData, SetOptions.merge())
                .addOnSuccessListener(aVoid -> {
                    startActivity(new Intent(LoginActivity.this, AdminActivity.class));
                    finish();
                });
        } else {
            db.collection("users").document(uid).get().addOnSuccessListener(doc -> {
                if (doc.exists() && Boolean.TRUE.equals(doc.getBoolean("blocked"))) {
                    auth.signOut();
                    Toast.makeText(this, "Your account has been blocked by admin.", Toast.LENGTH_LONG).show();
                } else {
                    startActivity(new Intent(LoginActivity.this, MainActivity.class));
                    finish();
                }
            });
        }
    }
}
