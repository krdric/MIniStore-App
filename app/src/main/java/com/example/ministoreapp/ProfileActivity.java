package com.example.ministoreapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.ministoreapp.database.AppDatabase;
import com.example.ministoreapp.model.User;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class ProfileActivity extends AppCompatActivity {

    private static final int PICK_IMAGE_REQUEST = 1;

    private ImageView ivProfileImage;
    private TextView tvUserName, tvUserEmail, tvUserPhone, tvUserEmailDetail;
    private FloatingActionButton fabEditImage;
    private Button btnLogout, btnOrderHistory;
    
    private AppDatabase db;
    private User currentUser;
    private String userIdentifier;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        db = AppDatabase.getInstance(this);
        SharedPreferences pref = getSharedPreferences("user_prefs", MODE_PRIVATE);
        userIdentifier = pref.getString("userIdentifier", "");

        ivProfileImage = findViewById(R.id.ivProfileImage);
        tvUserName = findViewById(R.id.tvUserName);
        tvUserEmail = findViewById(R.id.tvUserEmail);
        tvUserPhone = findViewById(R.id.tvUserPhone);
        tvUserEmailDetail = findViewById(R.id.tvUserEmailDetail);
        fabEditImage = findViewById(R.id.fabEditImage);
        btnLogout = findViewById(R.id.btnLogout);
        btnOrderHistory = findViewById(R.id.btnOrderHistory);

        findViewById(R.id.toolbar).setOnClickListener(v -> finish());

        loadUserData();

        btnOrderHistory.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, OrderHistoryActivity.class);
            startActivity(intent);
        });

        fabEditImage.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            startActivityForResult(intent, PICK_IMAGE_REQUEST);
        });

        btnLogout.setOnClickListener(v -> {
            pref.edit().clear().apply();
            Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void loadUserData() {
        new Thread(() -> {
            currentUser = db.userDao().getUserByEmail(userIdentifier);
            if (currentUser == null) {
                currentUser = db.userDao().getUserByPhone(userIdentifier);
            }

            if (currentUser != null) {
                runOnUiThread(() -> {
                    tvUserName.setText(currentUser.getName());
                    tvUserEmail.setText(currentUser.getEmail());
                    tvUserPhone.setText(currentUser.getPhoneNumber());
                    tvUserEmailDetail.setText(currentUser.getEmail());

                    if (currentUser.getProfileImage() != null) {
                        Glide.with(this)
                                .load(currentUser.getProfileImage())
                                .circleCrop()
                                .into(ivProfileImage);
                    }
                });
            }
        }).start();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri imageUri = data.getData();
            saveProfileImage(imageUri);
        }
    }

    private void saveProfileImage(Uri imageUri) {
        new Thread(() -> {
            try {
                // Save image to internal storage
                InputStream inputStream = getContentResolver().openInputStream(imageUri);
                File file = new File(getFilesDir(), "profile_" + currentUser.getId() + ".jpg");
                FileOutputStream outputStream = new FileOutputStream(file);
                
                byte[] buffer = new byte[1024];
                int bytesRead;
                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, bytesRead);
                }
                
                outputStream.close();
                inputStream.close();

                // Update database
                currentUser.setProfileImage(file.getAbsolutePath());
                db.userDao().updateUser(currentUser);

                runOnUiThread(() -> {
                    Glide.with(this)
                            .load(file.getAbsolutePath())
                            .circleCrop()
                            .into(ivProfileImage);
                    Toast.makeText(this, "Profile picture updated", Toast.LENGTH_SHORT).show();
                });

            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> Toast.makeText(this, "Failed to update profile picture", Toast.LENGTH_SHORT).show());
            }
        }).start();
    }
}