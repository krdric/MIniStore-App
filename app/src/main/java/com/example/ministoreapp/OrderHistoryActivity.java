package com.example.ministoreapp;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.ministoreapp.database.AppDatabase;
import com.example.ministoreapp.model.Order;
import java.util.List;

public class OrderHistoryActivity extends AppCompatActivity {

    private RecyclerView rvOrderHistory;
    private OrderAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_history);

        rvOrderHistory = findViewById(R.id.rvOrderHistory);
        rvOrderHistory.setLayoutManager(new LinearLayoutManager(this));

        android.content.SharedPreferences pref = getSharedPreferences("user_prefs", MODE_PRIVATE);
        String userIdentifier = pref.getString("userIdentifier", "Guest");

        new Thread(() -> {
            List<Order> orderList = AppDatabase.getInstance(this).orderDao().getOrdersByUser(userIdentifier);
            runOnUiThread(() -> {
                adapter = new OrderAdapter(orderList);
                rvOrderHistory.setAdapter(adapter);
            });
        }).start();
    }
}