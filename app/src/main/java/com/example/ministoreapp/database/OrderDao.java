package com.example.ministoreapp.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import com.example.ministoreapp.model.Order;
import java.util.List;

@Dao
public interface OrderDao {
    @Insert
    void insertOrder(Order order);

    @Query("SELECT * FROM orders WHERE userIdentifier = :userId ORDER BY id DESC")
    List<Order> getOrdersByUser(String userId);

    @Query("SELECT COUNT(*) FROM orders WHERE userIdentifier = :userId")
    int getOrderCount(String userId);
}