package com.example.bausttrader;

import com.google.firebase.Timestamp;

public class Product {
    private String productId, title, description, price, imageUrl, sellerId, sellerUsername;
    private String availability, location, contact, category, condition, status;
    private Timestamp timestamp;
    private boolean active = true;
    private boolean deleted = false;

    public Product() {
        // Required for Firebase
        this.active = true;
        this.deleted = false;
    }

    public Product(String productId, String title, String description, String price, String imageUrl, String sellerId, String sellerUsername, String availability, String location, String contact, String category, String condition, Timestamp timestamp) {
        this.productId = productId;
        this.title = title;
        this.description = description;
        this.price = price;
        this.imageUrl = imageUrl;
        this.sellerId = sellerId;
        this.sellerUsername = sellerUsername;
        this.availability = availability;
        this.location = location;
        this.contact = contact;
        this.category = category;
        this.condition = condition;
        this.status = "Active";
        this.timestamp = timestamp;
        this.active = true;
        this.deleted = false;
    }

    // Getters and Setters
    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getPrice() { return price; }
    public void setPrice(String price) { this.price = price; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getSellerId() { return sellerId; }
    public void setSellerId(String sellerId) { this.sellerId = sellerId; }
    public String getSellerUsername() { return sellerUsername; }
    public void setSellerUsername(String sellerUsername) { this.sellerUsername = sellerUsername; }
    public String getAvailability() { return availability; }
    public void setAvailability(String availability) { this.availability = availability; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getContact() { return contact; }
    public void setContact(String contact) { this.contact = contact; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getCondition() { return condition; }
    public void setCondition(String condition) { this.condition = condition; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Timestamp getTimestamp() { return timestamp; }
    public void setTimestamp(Timestamp timestamp) { this.timestamp = timestamp; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public boolean isDeleted() { return deleted; }
    public void setDeleted(boolean deleted) { this.deleted = deleted; }
}
