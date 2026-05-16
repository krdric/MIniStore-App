package com.example.ministoreapp.model;

import java.io.Serializable;

public class Product implements Serializable {
    private String id;
    private String name;
    private String description;
    private double price;
    private double originalPrice;
    private String discount;
    private float rating;
    private String imageUrl;
    private String category;

    public Product(String id, String name, String description, double price, double originalPrice, String discount, float rating, String imageUrl, String category) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.originalPrice = originalPrice;
        this.discount = discount;
        this.rating = rating;
        this.imageUrl = imageUrl;
        this.category = category;
    }

    public int getId() { 
        try {
            return Integer.parseInt(id);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public double getPrice() { return price; }
    public double getOriginalPrice() { return originalPrice; }
    public String getDiscount() { return discount; }
    public float getRating() { return rating; }
    public String getImageUrl() { return imageUrl; }
    public String getCategory() { return category; }
}