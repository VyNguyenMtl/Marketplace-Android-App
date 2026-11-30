package com.example.marketplace_app.firebase;

import androidx.annotation.NonNull;

import com.example.marketplace_app.models.CartItem;
import com.example.marketplace_app.models.Order;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * OrderRepository:
 * Handles placing orders, querying buyer order history, and letting sellers read and update
 * their orders at /Orders/{orderId}.
 */
public class OrderRepository {

    private final FirebaseManager firebase = FirebaseManager.getInstance();

    // 1st: Places orders (grouped by seller) AND empties the buyer's cart in ONE atomic write transaction.
    public void placeOrders(String buyerId, String buyerName, List<CartItem> cartItems,
                            String currency, double rate, DataCallback<Integer> callback) {

        // Step A: Group cart items by seller ID
        Map<String, List<CartItem>> itemsBySeller = new LinkedHashMap<>();
        for (CartItem item : cartItems) {
            String sellerId = item.getSellerId() == null ? "unknown" : item.getSellerId();
            itemsBySeller.computeIfAbsent(sellerId, k -> new ArrayList<>()).add(item);
        }

        // Step B: Build one Order object per seller and map database updates
        Map<String, Object> updates = new HashMap<>();
        for (Map.Entry<String, List<CartItem>> entry : itemsBySeller.entrySet()) {
            double total = 0;
            for (CartItem item : entry.getValue()) {
                total += item.getSubtotal();
            }

            String orderId = firebase.ordersRef().push().getKey();
            Order order = new Order();
            order.setOrderId(orderId);
            order.setBuyerId(buyerId);
            order.setBuyerName(buyerName);
            order.setSellerId(entry.getKey());
            order.setItems(entry.getValue());
            order.setTotalAmount(total);
            order.setCurrency(currency);
            order.setTotalInCurrency(total * rate);
            order.setCreatedAt(System.currentTimeMillis());
            order.setStatus(Order.STATUS_PENDING);

            updates.put(FirebaseManager.NODE_ORDERS + "/" + orderId, order);
        }

        // Step C: Delete the cart by setting /Carts/{buyerId} to null
        updates.put(FirebaseManager.NODE_CARTS + "/" + buyerId, null);

        // Step D: Execute atomic multi-location update in Firebase
        int orderCount = itemsBySeller.size();
        firebase.rootRef().updateChildren(updates)
                .addOnSuccessListener(unused -> callback.onSuccess(orderCount))
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    // 2nd: Listens live to orders belonging to the logged-in buyer ("Orders where buyerId = me")
    public ValueEventListener listenToBuyerOrders(String buyerId, DataCallback<List<Order>> callback) {
        ValueEventListener listener = ordersListener(callback);
        buyerOrdersQuery(buyerId).addValueEventListener(listener);
        return listener;
    }

    // 3rd: Stops listening to buyer orders when OrdersActivity closes
    public void stopListening(String buyerId, ValueEventListener listener) {
        if (listener != null) {
            buyerOrdersQuery(buyerId).removeEventListener(listener);
        }
    }

    // 4th: Helper method to build a Firebase query filtering Orders by buyerId
    private Query buyerOrdersQuery(String buyerId) {
        return firebase.ordersRef().orderByChild("buyerId").equalTo(buyerId);
    }

    // 5th: Listens live to orders for the logged-in seller ("Orders where sellerId = me")
    public ValueEventListener listenToSellerOrders(String sellerId, DataCallback<List<Order>> callback) {
        ValueEventListener listener = ordersListener(callback);
        sellerOrdersQuery(sellerId).addValueEventListener(listener);
        return listener;
    }

    // 6th: Stops listening to seller orders when the seller screen closes
    public void stopListeningSellerOrders(String sellerId, ValueEventListener listener) {
        if (listener != null) {
            sellerOrdersQuery(sellerId).removeEventListener(listener);
        }
    }

    // 7th: Seller moves an order to a new status by writing /Orders/{orderId}/status
    public void updateOrderStatus(String orderId, String status, DataCallback<Void> callback) {
        firebase.ordersRef().child(orderId).child("status").setValue(status)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    // 8th: Helper method to build a Firebase query filtering Orders by sellerId
    private Query sellerOrdersQuery(String sellerId) {
        return firebase.ordersRef().orderByChild("sellerId").equalTo(sellerId);
    }

    // 9th: Shared listener that turns an Orders snapshot into a List<Order> (buyer and seller queries)
    private ValueEventListener ordersListener(DataCallback<List<Order>> callback) {
        return new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Order> orders = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    Order order = child.getValue(Order.class);
                    if (order != null) {
                        order.setOrderId(child.getKey());
                        orders.add(order);
                    }
                }
                callback.onSuccess(orders);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.getMessage());
            }
        };
    }
}
