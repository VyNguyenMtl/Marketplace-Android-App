package com.example.marketplace_app.firebase;

import androidx.annotation.NonNull;

import com.example.marketplace_app.models.Product;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ProductRepository: Handles reading product data (buyers) and managing a seller's own products in Firebase Realtime Database.
 */
public class ProductRepository {

    // Access the shared FirebaseManager instance
    private final FirebaseManager firebase = FirebaseManager.getInstance();

    /**
     * Listens live to the "Products/" node in Firebase.
     * Whenever a product is added, updated, or deleted in Firebase,
     * onDataChange() runs automatically and returns the updated product list.
     */
    public ValueEventListener listenToProducts(DataCallback<List<Product>> callback) {
        ValueEventListener listener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Product> products = new ArrayList<>();
                // Loop through each product under the "Products" node in Firebase
                for (DataSnapshot child : snapshot.getChildren()) {
                    Product product = child.getValue(Product.class);
                    if (product != null) {
                        // Set the unique Firebase key as the product ID
                        product.setProductId(child.getKey());
                        products.add(product);
                    }
                }
                // Send the full list back to ProductListFragment
                callback.onSuccess(products);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.getMessage());
            }
        };

        // Attach listener to Firebase Realtime Database at /Products node
        firebase.productsRef().addValueEventListener(listener);
        return listener;
    }

    /** Stops listening to Firebase when the Fragment/Activity is closed */
    public void stopListening(ValueEventListener listener) {
        if (listener != null) {
            firebase.productsRef().removeEventListener(listener);
        }
    }

    /** Reads a single product by ID (used when opening ProductDetailActivity) */
    public void getProduct(String productId, DataCallback<Product> callback) {
        firebase.productsRef().child(productId).get()
                .addOnSuccessListener(snapshot -> {
                    Product product = snapshot.getValue(Product.class);
                    if (product != null) {
                        product.setProductId(snapshot.getKey());
                    }
                    callback.onSuccess(product);
                })
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    // Seller 1st: Listens live to products owned by one seller ("Products where sellerId = me")
    public ValueEventListener listenToSellerProducts(String sellerId, DataCallback<List<Product>> callback) {
        ValueEventListener listener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Product> products = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    Product product = child.getValue(Product.class);
                    if (product != null) {
                        product.setProductId(child.getKey());
                        products.add(product);
                    }
                }
                callback.onSuccess(products);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.getMessage());
            }
        };
        sellerProductsQuery(sellerId).addValueEventListener(listener);
        return listener;
    }

    // Seller 2nd: Stops the seller product listener when the seller screen closes
    public void stopListeningSellerProducts(String sellerId, ValueEventListener listener) {
        if (listener != null) {
            sellerProductsQuery(sellerId).removeEventListener(listener);
        }
    }

    // Seller 3rd: Creates a new product at /Products/{newId} and returns the generated ID
    public void addProduct(Product product, DataCallback<String> callback) {
        String productId = firebase.productsRef().push().getKey();
        if (productId == null) {
            callback.onError("Could not create product ID");
            return;
        }
        product.setProductId(productId);
        firebase.productsRef().child(productId).setValue(product)
                .addOnSuccessListener(unused -> callback.onSuccess(productId))
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    // Seller 4th: Updates only name, description and price so sellerId is never overwritten
    public void updateProduct(Product product, DataCallback<Void> callback) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("productName", product.getProductName());
        updates.put("description", product.getDescription());
        updates.put("price", product.getPrice());
        firebase.productsRef().child(product.getProductId()).updateChildren(updates)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    // Seller 5th: Deletes a product. Carts keep their own copy of name and price, so they still work
    public void deleteProduct(String productId, DataCallback<Void> callback) {
        firebase.productsRef().child(productId).removeValue()
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    // Seller 6th: Helper to build a Firebase query filtering Products by sellerId
    private Query sellerProductsQuery(String sellerId) {
        return firebase.productsRef().orderByChild("sellerId").equalTo(sellerId);
    }
}
