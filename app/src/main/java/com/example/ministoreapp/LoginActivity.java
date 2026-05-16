package com.example.ministoreapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.ministoreapp.database.AppDatabase;
import com.example.ministoreapp.model.User;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Random;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etIdentifier, etPassword;
    private Button btnLogin;
    private TextView tvRegister;
    private AppDatabase db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Check if user is already logged in
        SharedPreferences pref = getSharedPreferences("user_prefs", MODE_PRIVATE);
        if (pref.getBoolean("isLoggedIn", false)) {
            startActivity(new Intent(LoginActivity.this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_login);

        db = AppDatabase.getInstance(this);

        etIdentifier = findViewById(R.id.etIdentifier);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvRegister = findViewById(R.id.tvRegister);

        btnLogin.setOnClickListener(v -> {
            String identifier = etIdentifier.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            if (identifier.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            // Login check using either Email or Phone Number
            new Thread(() -> {
                User user = db.userDao().login(identifier, password);
                runOnUiThread(() -> {
                    if (user != null) {
                        if (user.isVerified()) {
                            // User is already verified, log in directly
                            pref.edit()
                                    .putBoolean("isLoggedIn", true)
                                    .putString("userIdentifier", identifier)
                                    .apply();

                            startActivity(new Intent(LoginActivity.this, MainActivity.class));
                            finish();
                        } else {
                            // First time login - Generate a random 4-digit OTP
                            String otp = String.format("%04d", new Random().nextInt(10000));
                            
                            // Show OTP on front (Toast)
                            Toast.makeText(this, "Your Login OTP is: " + otp, Toast.LENGTH_LONG).show();
                            
                            sendSmsOtp(user.getPhoneNumber(), otp, identifier);
                        }
                    } else {
                        Toast.makeText(this, "Invalid credentials", Toast.LENGTH_SHORT).show();
                    }
                });
            }).start();
        });

        tvRegister.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
        });
    }

    private void sendSmsOtp(String phone, String otp, String identifier) {
        String message = "Your OTP for MiniStore App login is: " + otp;
        
        try {
            SmsManager smsManager = SmsManager.getDefault();
            smsManager.sendTextMessage(phone, null, message, null, null);
            Toast.makeText(this, "OTP sent to " + phone, Toast.LENGTH_SHORT).show();
            
            // Show notification with OTP
            NotificationHelper.showOtpNotification(LoginActivity.this, otp);
        } catch (Exception e) {
            Toast.makeText(this, "SMS sending failed. Check permissions.", Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }

        // Proceed to verification screen
        Intent intent = new Intent(LoginActivity.this, OtpVerificationActivity.class);
        intent.putExtra("phone", phone);
        intent.putExtra("otp", otp);
        intent.putExtra("identifier", identifier);
        intent.putExtra("isLogin", true);
        startActivity(intent);
    }
}