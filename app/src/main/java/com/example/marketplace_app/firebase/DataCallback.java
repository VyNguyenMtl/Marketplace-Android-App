package com.example.marketplace_app.firebase;

/**
 * DataCallback<T> Generic Interface:
 * Used for returning async database results or errors back to Activities and Fragments.
 *
 * @param <T> The type of data returned on success (e.g. User, List<Product>, Integer)
 */
public interface DataCallback<T> {

    // 1st: Called when asynchronous Firebase operation completes successfully
    void onSuccess(T data);

    // 2nd: Called when an error occurs during Firebase operation
    void onError(String message);
}
