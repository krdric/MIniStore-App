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

public class OtpVerificationActivity extends AppCompatActivity {

    private TextInputEditText etOtp;
    private Button btnVerify;
    private TextView tvResend;
    private AppDatabase db;
    private String name, email, phone, password, correctOtp;
    private static final int SMS_PERMISSION_CODE = 101;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_otp_verification);

        db = AppDatabase.getInstance(this);

        name = getIntent().getStringExtra("name");
        email = getIntent().getStringExtra("email");
        phone = getIntent().getStringExtra("phone");
        password = getIntent().getStringExtra("password");
        correctOtp = getIntent().getStringExtra("otp");

        etOtp = findViewById(R.id.etOtp);
        btnVerify = findViewById(R.id.btnVerify);
        tvResend = findViewById(R.id.tvResend);

        tvResend.setOnClickListener(v -> resendSmsOtp());

        btnVerify.setOnClickListener(v -> {
            String enteredOtp = etOtp.getText().toString();

            if (enteredOtp.equals(correctOtp)) {
                if (getIntent().getBooleanExtra("isLogin", false)) {
                    // Handle Login OTP
                    String identifier = getIntent().getStringExtra("identifier");
                    new Thread(() -> {
                        // Mark user as verified in DB so they don't get asked again
                        User user = db.userDao().getUserByPhone(identifier);
                        if (user == null) user = db.userDao().getUserByEmail(identifier);
                        
                        if (user != null) {
                            user.setVerified(true);
                            db.userDao().updateUser(user);
                        }

                        runOnUiThread(() -> {
                            android.content.SharedPreferences pref = getSharedPreferences("user_prefs", MODE_PRIVATE);
                            pref.edit()
                                    .putBoolean("isLoggedIn", true)
                                    .putString("userIdentifier", identifier)
                                    .apply();

                            Toast.makeText(this, "Login successful!", Toast.LENGTH_SHORT).show();
                            Intent intent = new Intent(OtpVerificationActivity.this, MainActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(intent);
                            finish();
                        });
                    }).start();
                } else {
                    // Handle Registration OTP
                    new Thread(() -> {
                        User newUser = new User(email, phone, password, name);
                        db.userDao().registerUser(newUser);
                        runOnUiThread(() -> {
                            Toast.makeText(this, "Verification successful! Please login.", Toast.LENGTH_LONG).show();
                            Intent intent = new Intent(OtpVerificationActivity.this, LoginActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                            startActivity(intent);
                            finish();
                        });
                    }).start();
                }
            } else {
                Toast.makeText(this, "Invalid OTP", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void resendSmsOtp() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.SEND_SMS}, SMS_PERMISSION_CODE);
        } else {
            performSmsResend();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == SMS_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                performSmsResend();
            } else {
                Toast.makeText(this, "Permission denied to send SMS.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void performSmsResend() {
        // Generate a new OTP for resend
        correctOtp = String.format("%04d", new Random().nextInt(10000));
        
        // Show OTP on front (Toast)
        Toast.makeText(this, "Your Resend OTP is: " + correctOtp, Toast.LENGTH_LONG).show();

        String message = "Your OTP for MiniStore App is: " + correctOtp;
        
        try {
            SmsManager smsManager = SmsManager.getDefault();
            smsManager.sendTextMessage(phone, null, message, null, null);
            Toast.makeText(this, "OTP sent to " + phone, Toast.LENGTH_SHORT).show();
            
            // Show notification with OTP
            NotificationHelper.showOtpNotification(this, correctOtp);
        } catch (Exception e) {
            Toast.makeText(this, "SMS sending failed. Check permissions.", Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }
    }
}