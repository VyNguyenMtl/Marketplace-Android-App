package com.example.marketplace_app.firebase;

import androidx.annotation.NonNull;

import com.example.marketplace_app.models.CartItem;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

/**
 * CartRepository:
 * Handles database operations for the buyer's cart stored at /Carts/{buyerUid}/{productId}.
 */
public class CartRepository {

    // Access the shared singleton instance of FirebaseManager
    private final FirebaseManager firebase = FirebaseManager.getInstance();

    // 1st: Returns the DatabaseReference pointer to the buyer's cart node at /Carts/{buyerUid}
    private DatabaseReference cartOf(String buyerUid) {
        return firebase.cartsRef().child(buyerUid);
    }

    // 2nd: Adds a product to the buyer's cart. If item already exists, updates quantity.
    public void addToCart(String buyerUid, CartItem item, DataCallback<Void> callback) {
        DatabaseReference itemRef = cartOf(buyerUid).child(item.getProductId());
        itemRef.get().addOnSuccessListener(snapshot -> {
            CartItem existing = snapshot.getValue(CartItem.class);
            if (existing != null) {
                // If item is already in cart, sum existing + new quantity
                item.setQuantity(Math.min(CartItem.MAX_QUANTITY, existing.getQuantity() + item.getQuantity()));
            }
            itemRef.setValue(item)
                    .addOnSuccessListener(unused -> callback.onSuccess(null))
                    .addOnFailureListener(e -> callback.onError(e.getMessage()));
        }).addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    // 3rd: Listens live to changes in the buyer's cart at /Carts/{buyerUid}
    public ValueEventListener listenToCart(String buyerUid, DataCallback<List<CartItem>> callback) {
        ValueEventListener listener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<CartItem> items = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    CartItem item = child.getValue(CartItem.class);
                    if (item != null) {
                        item.setProductId(child.getKey());
                        items.add(item);
                    }
                }
                callback.onSuccess(items);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.getMessage());
            }
        };
        cartOf(buyerUid).addValueEventListener(listener);
        return listener;
    }

    // 4th: Stops listening to live cart changes when CartActivity closes
    public void stopListening(String buyerUid, ValueEventListener listener) {
        if (listener != null) {
            cartOf(buyerUid).removeEventListener(listener);
        }
    }

    // 5th: Updates the quantity of a specific item in the buyer's cart
    public void updateQuantity(String buyerUid, String productId, int quantity) {
        cartOf(buyerUid).child(productId).child("quantity").setValue(quantity);
    }

    // 6th: Removes a specific item from the buyer's cart
    public void removeItem(String buyerUid, String productId) {
        cartOf(buyerUid).child(productId).removeValue();
    }
}
