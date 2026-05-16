package com.example.ministoreapp.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.ministoreapp.model.User;

@Dao
public interface UserDao {
    @Insert
    void registerUser(User user);

    @Query("SELECT * FROM users WHERE (email = :identifier OR phoneNumber = :identifier) AND password = :password")
    User login(String identifier, String password);

    @Query("SELECT * FROM users WHERE email = :email")
    User getUserByEmail(String email);

    @Query("SELECT * FROM users WHERE phoneNumber = :phone")
    User getUserByPhone(String phone);

    @androidx.room.Update
    void updateUser(User user);
}