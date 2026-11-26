package com.example.marketplace_app.models;

/**
 * Product Data Model Class:
 * Represents a single product listed in the marketplace.
 * Used for converting JSON from Firebase Realtime Database at /Products/{productId} into Java objects.
 */
public class Product {

    private String productId;
    private String productName;
    private String description;
    private double price;
    private String sellerId;

    // 1st: Required empty constructor for Firebase deserialization via snapshot.getValue(Product.class)
    public Product() {
    }

    // 2nd: Parameterized constructor used when a seller creates a new product
    public Product(String productId,
                   String productName,
                   String description,
                   double price,
                   String sellerId) {
        this.productId = productId;
        this.productName = productName;
        this.description = description;
        this.price = price;
        this.sellerId = sellerId;
    }

    // 3rd: Getter for Product ID
    public String getProductId() {
        return productId;
    }

    // 4th: Setter for Product ID
    public void setProductId(String productId) {
        this.productId = productId;
    }

    // 5th: Getter for Product Name
    public String getProductName() {
        return productName;
    }

    // 6th: Setter for Product Name
    public void setProductName(String productName) {
        this.productName = productName;
    }

    // 7th: Getter for Product Description
    public String getDescription() {
        return description;
    }

    // 8th: Setter for Product Description
    public void setDescription(String description) {
        this.description = description;
    }

    // 9th: Getter for Product Price
    public double getPrice() {
        return price;
    }

    // 10th: Setter for Product Price
    public void setPrice(double price) {
        this.price = price;
    }

    // 11th: Getter for Seller ID who owns this product
    public String getSellerId() {
        return sellerId;
    }

    // 12th: Setter for Seller ID
    public void setSellerId(String sellerId) {
        this.sellerId = sellerId;
    }
}
