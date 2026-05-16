package com.example.ministoreapp.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.ministoreapp.model.CartItem;

import java.util.List;

@Dao
public interface CartDao {
    @Insert
    void addToCart(CartItem cartItem);

    @Update
    void updateCart(CartItem cartItem);

    @Delete
    void removeFromCart(CartItem cartItem);

    @Query("SELECT * FROM cart_items")
    LiveData<List<CartItem>> getAllCartItems();

    @Query("SELECT * FROM cart_items WHERE productId = :productId LIMIT 1")
    CartItem getCartItemByProductId(int productId);

    @Query("DELETE FROM cart_items")
    void clearCart();
}
