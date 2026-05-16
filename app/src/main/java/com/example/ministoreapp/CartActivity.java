package com.example.ministoreapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.lifecycle.Observer;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ministoreapp.database.AppDatabase;
import com.example.ministoreapp.model.CartItem;

import java.util.List;

public class CartActivity extends AppCompatActivity {

    private RecyclerView rvCart;
    private CartAdapter adapter;
    private TextView tvTotal;
    private Button btnPlaceOrder;
    private AppDatabase db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cart);

        Toolbar toolbar = findViewById(R.id.cartToolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> onBackPressed());

        db = AppDatabase.getInstance(this);
        rvCart = findViewById(R.id.rvCart);
        tvTotal = findViewById(R.id.tvTotalAmount);
        btnPlaceOrder = findViewById(R.id.btnPlaceOrder);

        adapter = new CartAdapter();
        rvCart.setLayoutManager(new LinearLayoutManager(this));
        rvCart.setAdapter(adapter);

        db.cartDao().getAllCartItems().observe(this, new Observer<List<CartItem>>() {
            @Override
            public void onChanged(List<CartItem> cartItems) {
                adapter.setCartItems(cartItems);
                updateTotal(cartItems);
            }
        });

        adapter.setOnItemRemoveListener(item -> {
            new Thread(() -> {
                db.cartDao().removeFromCart(item);
                runOnUiThread(() -> Toast.makeText(this, "Item removed", Toast.LENGTH_SHORT).show());
            }).start();
        });

        btnPlaceOrder.setOnClickListener(v -> {
            double total = 0;
            // Get total from adapter or calculate here
            // For simplicity, let's pass a flag to CheckoutActivity to calculate or handle cart items
            Intent checkoutIntent = new Intent(CartActivity.this, CheckoutActivity.class);
            checkoutIntent.putExtra("isFromCart", true);
            // We can pass total calculated in updateTotal
            startActivity(checkoutIntent);
        });
    }

    private void updateTotal(List<CartItem> items) {
        double total = 0;
        for (CartItem item : items) {
            total += item.getPrice() * item.getQuantity();
        }
        tvTotal.setText(String.format("Total: ₹%.0f", total));
        btnPlaceOrder.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
        
        // Finalize total for intent if needed
        final double finalTotal = total;
        btnPlaceOrder.setOnClickListener(v -> {
            Intent checkoutIntent = new Intent(CartActivity.this, CheckoutActivity.class);
            checkoutIntent.putExtra("isFromCart", true);
            checkoutIntent.putExtra("totalAmount", finalTotal);
            startActivity(checkoutIntent);
        });
    }
}
