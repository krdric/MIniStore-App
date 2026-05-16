package com.example.ministoreapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.ministoreapp.database.AppDatabase;
import com.example.ministoreapp.model.User;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Random;

public class RegisterActivity extends AppCompatActivity {

    private TextInputEditText etName, etEmail, etPhone, etPassword;
    private Button btnRegister;
    private TextView tvLogin;
    private AppDatabase db;

    private static final int SMS_PERMISSION_CODE = 100;
    private String pendingPhone, pendingOtp, pendingName, pendingEmail, pendingPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        db = AppDatabase.getInstance(this);

        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPhone = findViewById(R.id.etPhone);
        etPassword = findViewById(R.id.etPassword);
        btnRegister = findViewById(R.id.btnRegister);
        tvLogin = findViewById(R.id.tvLogin);

        btnRegister.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            if (name.isEmpty() || phone.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Name, Phone, and Password are required", Toast.LENGTH_SHORT).show();
                return;
            }

            if (phone.length() < 10) {
                Toast.makeText(this, "Enter a valid 10-digit phone number", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!email.isEmpty() && !email.toLowerCase().endsWith("@gmail.com")) {
                Toast.makeText(this, "If provided, email must be @gmail.com", Toast.LENGTH_SHORT).show();
                return;
            }

            new Thread(() -> {
                User existingUserPhone = db.userDao().getUserByPhone(phone);
                User existingUserEmail = null;
                if (!email.isEmpty()) {
                    existingUserEmail = db.userDao().getUserByEmail(email);
                }

                User finalExistingUserEmail = existingUserEmail;
                runOnUiThread(() -> {
                    if (existingUserPhone != null) {
                        Toast.makeText(this, "Phone number already registered", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (finalExistingUserEmail != null) {
                        Toast.makeText(this, "Email already registered", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    // Generate a random 4-digit OTP
                    String otp = String.format("%04d", new Random().nextInt(10000));
                    
                    // Store pending data
                    pendingPhone = phone;
                    pendingOtp = otp;
                    pendingName = name;
                    pendingEmail = email;
                    pendingPassword = password;

                    checkSmsPermissionAndSend();
                });
            }).start();
        });

        tvLogin.setOnClickListener(v -> finish());
    }

    private void checkSmsPermissionAndSend() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.SEND_SMS}, SMS_PERMISSION_CODE);
        } else {
            // Show OTP on front (Toast)
            Toast.makeText(this, "Your Registration OTP is: " + pendingOtp, Toast.LENGTH_LONG).show();
            sendSmsOtp(pendingPhone, pendingOtp, pendingName, pendingEmail, pendingPassword);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == SMS_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Your Registration OTP is: " + pendingOtp, Toast.LENGTH_LONG).show();
                sendSmsOtp(pendingPhone, pendingOtp, pendingName, pendingEmail, pendingPassword);
            } else {
                Toast.makeText(this, "SMS permission denied. OTP will not be sent via SMS.", Toast.LENGTH_LONG).show();
                // We still show the OTP in Toast so they can proceed in this demo
                Toast.makeText(this, "Manual OTP (for testing): " + pendingOtp, Toast.LENGTH_LONG).show();
                
                // Allow proceeding even if SMS fails for demo purposes, or you can block it
                proceedToVerification();
            }
        }
    }

    private void proceedToVerification() {
        Intent intent = new Intent(RegisterActivity.this, OtpVerificationActivity.class);
        intent.putExtra("name", pendingName);
        intent.putExtra("email", pendingEmail);
        intent.putExtra("phone", pendingPhone);
        intent.putExtra("password", pendingPassword);
        intent.putExtra("otp", pendingOtp);
        intent.putExtra("isLogin", false);
        startActivity(intent);
    }

    private void sendSmsOtp(String phone, String otp, String name, String email, String password) {
        String message = "Your OTP for MiniStore App registration is: " + otp;

        try {
            SmsManager smsManager = SmsManager.getDefault();
            smsManager.sendTextMessage(phone, null, message, null, null);
            Toast.makeText(this, "OTP sent to " + phone, Toast.LENGTH_SHORT).show();
            
            // Show notification with OTP
            NotificationHelper.showOtpNotification(RegisterActivity.this, otp);
        } catch (Exception e) {
            Toast.makeText(this, "SMS sending failed. Check permissions.", Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }

        proceedToVerification();
    }
}