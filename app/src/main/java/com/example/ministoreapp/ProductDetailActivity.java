package com.example.ministoreapp;

import android.content.Intent;
import android.graphics.Paint;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.bumptech.glide.Glide;
import com.example.ministoreapp.database.AppDatabase;
import com.example.ministoreapp.model.CartItem;
import com.example.ministoreapp.model.Product;

public class ProductDetailActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_detail);

        Toolbar toolbar = findViewById(R.id.detailToolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("");
        }
        toolbar.setNavigationOnClickListener(v -> onBackPressed());

        Product product = (Product) getIntent().getSerializableExtra("product");
        if (product != null) {
            ImageView ivProduct = findViewById(R.id.ivProductLarge);
            TextView tvName = findViewById(R.id.tvDetailName);
            TextView tvRating = findViewById(R.id.tvDetailRating);
            TextView tvPrice = findViewById(R.id.tvDetailPrice);
            TextView tvOriginalPrice = findViewById(R.id.tvDetailOriginalPrice);
            TextView tvDiscount = findViewById(R.id.tvDetailDiscount);
            TextView tvDesc = findViewById(R.id.tvDetailDesc);

            Glide.with(this).load(product.getImageUrl()).into(ivProduct);
            tvName.setText(product.getName());
            tvRating.setText(String.valueOf(product.getRating()));
            tvPrice.setText(String.format("₹%.0f", product.getPrice()));
            tvOriginalPrice.setText(String.format("₹%.0f", product.getOriginalPrice()));
            tvOriginalPrice.setPaintFlags(tvOriginalPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            tvDiscount.setText(product.getDiscount());
            tvDesc.setText(product.getDescription());

            // Set dynamic delivery date (e.g., today + 3 days)
            java.util.Calendar calendar = java.util.Calendar.getInstance();
            calendar.add(java.util.Calendar.DAY_OF_YEAR, 3);
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("EEEE, dd MMM", java.util.Locale.getDefault());
            String deliveryDate = "Delivery by " + sdf.format(calendar.getTime());
            TextView tvDeliveryDate = findViewById(R.id.tvDeliveryDate);
            tvDeliveryDate.setText(deliveryDate);

            Button btnAddToCart = findViewById(R.id.btnAddToCart);
            btnAddToCart.setOnClickListener(v -> addToCart(product));

            Button btnBuyNow = findViewById(R.id.btnBuyNow);
            btnBuyNow.setOnClickListener(v -> {
                Intent checkoutIntent = new Intent(ProductDetailActivity.this, CheckoutActivity.class);
                checkoutIntent.putExtra("product", product);
                checkoutIntent.putExtra("isFromCart", false);
                startActivity(checkoutIntent);
            });
        }
    }

    private void addToCart(Product product) {
        AppDatabase db = AppDatabase.getInstance(this);
        new Thread(() -> {
            CartItem existingItem = db.cartDao().getCartItemByProductId(product.getId());
            if (existingItem != null) {
                existingItem.setQuantity(existingItem.getQuantity() + 1);
                db.cartDao().updateCart(existingItem);
            } else {
                CartItem newItem = new CartItem(
                        product.getId(),
                        product.getName(),
                        product.getPrice(),
                        product.getImageUrl(),
                        1
                );
                db.cartDao().addToCart(newItem);
            }
            runOnUiThread(() -> Toast.makeText(this, "Added to cart", Toast.LENGTH_SHORT).show());
        }).start();
    }
}