package com.example.marketplace_app.models;

import java.util.List;

/**
 * Order Data Model Class:
 * Represents a completed order placed by a buyer in the database at /Orders/{orderId}.
 * Contains order status, buyer name, list of CartItems, base CAD total, and converted total in buyer's currency.
 */
public class Order {

    // Order status constants
    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_CONFIRMED = "CONFIRMED";
    public static final String STATUS_SHIPPED = "SHIPPED";
    public static final String STATUS_CANCELLED = "CANCELLED";

    /**
     * Statuses a seller may move an order to from the given status.
     * PENDING -> CONFIRMED / CANCELLED, CONFIRMED -> SHIPPED / CANCELLED; SHIPPED and CANCELLED are final.
     */
    public static String[] nextStatuses(String status) {
        if (STATUS_PENDING.equals(status)) {
            return new String[]{STATUS_CONFIRMED, STATUS_CANCELLED};
        }
        if (STATUS_CONFIRMED.equals(status)) {
            return new String[]{STATUS_SHIPPED, STATUS_CANCELLED};
        }
        return new String[0];
    }

    private String orderId;
    private String buyerId;
    private String buyerName;
    private String sellerId;
    private List<CartItem> items;
    private double totalAmount;      // Base price in CAD
    private String currency;         // Currency chosen by buyer (e.g. "USD")
    private double totalInCurrency;  // Converted price using Frankfurter API rate
    private long createdAt;          // Timestamp in milliseconds
    private String status;

    // 1st: Required empty constructor for Firebase deserialization via snapshot.getValue(Order.class)
    public Order() {
    }

    // 2nd: Getter and Setter methods for order fields
    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public String getBuyerId() {
        return buyerId;
    }

    public void setBuyerId(String buyerId) {
        this.buyerId = buyerId;
    }

    public String getBuyerName() {
        return buyerName;
    }

    public void setBuyerName(String buyerName) {
        this.buyerName = buyerName;
    }

    public String getSellerId() {
        return sellerId;
    }

    public void setSellerId(String sellerId) {
        this.sellerId = sellerId;
    }

    public List<CartItem> getItems() {
        return items;
    }

    public void setItems(List<CartItem> items) {
        this.items = items;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(double totalAmount) {
        this.totalAmount = totalAmount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public double getTotalInCurrency() {
        return totalInCurrency;
    }

    public void setTotalInCurrency(double totalInCurrency) {
        this.totalInCurrency = totalInCurrency;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
