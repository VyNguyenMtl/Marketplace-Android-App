package com.example.marketplace_app.models;

import com.google.firebase.database.Exclude;

/**
 * User Data Model Class:
 * Represents a registered user (Buyer or Seller) in the Marketplace app.
 * Used for converting JSON from Firebase Realtime Database at /Users/{uid} into Java objects.
 */
public class User {

    // Role constants - Use these everywhere instead of typing "BUYER" / "SELLER" strings manually
    public static final String ROLE_BUYER = "BUYER";
    public static final String ROLE_SELLER = "SELLER";

    private String uid;
    private String name;
    private String email;
    private String role;

    // 1st: Required empty constructor for Firebase to instantiate objects when reading snapshot.getValue(User.class)
    public User() {
    }

    // 2nd: Parameterized constructor used when creating a new User object during Sign Up
    public User(String uid, String name, String email, String role) {
        this.uid = uid;
        this.name = name;
        this.email = email;
        this.role = role;
    }

    // 3rd: Getter for User UID
    public String getUid() {
        return uid;
    }

    // 4th: Setter for User UID
    public void setUid(String uid) {
        this.uid = uid;
    }

    // 5th: Getter for User Name
    public String getName() {
        return name;
    }

    // 6th: Setter for User Name
    public void setName(String name) {
        this.name = name;
    }

    // 7th: Getter for User Email
    public String getEmail() {
        return email;
    }

    // 8th: Setter for User Email
    public void setEmail(String email) {
        this.email = email;
    }

    // 9th: Getter for User Role ("BUYER" or "SELLER")
    public String getRole() {
        return role;
    }

    // 10th: Setter for User Role
    public void setRole(String role) {
        this.role = role;
    }

    // 11th: Every account can shop; the SELLER role only adds the right to list products (not stored in Firebase)
    @Exclude
    public boolean canSell() {
        return ROLE_SELLER.equals(role);
    }
}
