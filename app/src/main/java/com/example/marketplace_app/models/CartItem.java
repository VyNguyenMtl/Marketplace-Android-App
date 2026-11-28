package com.example.marketplace_app.models;

import com.google.firebase.database.Exclude;

/**
 * CartItem Data Model Class:
 * Represents one line item in a buyer's shopping cart located at /Carts/{buyerUid}/{productId}.
 * Copies product information so cart prices remain fixed even if a seller edits the product later.
 */
public class CartItem {

    // Most units of one product a buyer can hold in the cart
    public static final int MAX_QUANTITY = 99;

    private String productId;
    private String productName;
    private double price;
    private String sellerId;
    private int quantity;

    // 1st: Required empty constructor for Firebase snapshot.getValue(CartItem.class)
    public CartItem() {
    }

    // 2nd: Constructor used when a buyer adds a product to their shopping cart
    public CartItem(String productId, String productName, double price,
                    String sellerId, int quantity) {
        this.productId = productId;
        this.productName = productName;
        this.price = price;
        this.sellerId = sellerId;
        this.quantity = quantity;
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

    // 7th: Getter for Unit Price
    public double getPrice() {
        return price;
    }

    // 8th: Setter for Unit Price
    public void setPrice(double price) {
        this.price = price;
    }

    // 9th: Getter for Seller ID
    public String getSellerId() {
        return sellerId;
    }

    // 10th: Setter for Seller ID
    public void setSellerId(String sellerId) {
        this.sellerId = sellerId;
    }

    // 11th: Getter for Selected Quantity
    public int getQuantity() {
        return quantity;
    }

    // 12th: Setter for Selected Quantity
    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    // 13th: Helper method to calculate subtotal (price * quantity).
    // @Exclude tells Firebase NOT to save this calculated property in the database JSON.
    @Exclude
    public double getSubtotal() {
        return price * quantity;
    }
}
