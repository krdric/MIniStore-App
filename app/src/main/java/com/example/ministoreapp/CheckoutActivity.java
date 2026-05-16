package com.example.ministoreapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ministoreapp.database.AppDatabase;
import com.example.ministoreapp.model.Order;
import com.example.ministoreapp.model.Product;
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class CheckoutActivity extends AppCompatActivity {

    private TextInputEditText etName, etAddress;
    private RadioGroup rgPayment;
    private TextView tvOrderTotal;
    private Button btnConfirm;
    private double totalAmount = 0;
    private boolean isFromCart = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_checkout);

        etName = findViewById(R.id.etCheckoutName);
        etAddress = findViewById(R.id.etCheckoutAddress);
        rgPayment = findViewById(R.id.rgPayment);
        tvOrderTotal = findViewById(R.id.tvOrderTotal);
        btnConfirm = findViewById(R.id.btnConfirmOrder);

        isFromCart = getIntent().getBooleanExtra("isFromCart", false);
        
        if (isFromCart) {
            totalAmount = getIntent().getDoubleExtra("totalAmount", 0);
        } else {
            Product product = (Product) getIntent().getSerializableExtra("product");
            if (product != null) {
                totalAmount = product.getPrice();
            }
        }

        tvOrderTotal.setText(String.format("Total Payable: ₹%.0f", totalAmount));

        btnConfirm.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String address = etAddress.getText().toString().trim();

            if (name.isEmpty() || address.isEmpty()) {
                Toast.makeText(this, "Please enter your name and address", Toast.LENGTH_SHORT).show();
                return;
            }

            // Simulate order success
            new Thread(() -> {
                android.content.SharedPreferences pref = getSharedPreferences("user_prefs", MODE_PRIVATE);
                String userIdentifier = pref.getString("userIdentifier", "Guest");

                String productNames = isFromCart ? "Multiple Items (Cart)" : 
                    (getIntent().getSerializableExtra("product") != null ? 
                    ((Product) getIntent().getSerializableExtra("product")).getName() : "Unknown Product");

                String date = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(new Date());
                
                Order order = new Order(userIdentifier, productNames, totalAmount, date, address, "Ordered");
                AppDatabase.getInstance(this).orderDao().insertOrder(order);

                if (isFromCart) {
                    AppDatabase.getInstance(this).cartDao().clearCart();
                }

                runOnUiThread(() -> {
                    Toast.makeText(this, "Order placed successfully for " + name, Toast.LENGTH_LONG).show();
                    Intent intent = new Intent(CheckoutActivity.this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    startActivity(intent);
                    finish();
                });
            }).start();
        });
    }
}