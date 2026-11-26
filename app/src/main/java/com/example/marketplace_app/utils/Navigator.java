package com.example.marketplace_app.utils;

import android.app.Activity;
import android.content.Intent;

import com.example.marketplace_app.activities.auth.LoginActivity;
import com.example.marketplace_app.activities.buyer.BuyerDashboardActivity;
import com.example.marketplace_app.activities.seller.SellerDashboardActivity;
import com.example.marketplace_app.models.User;

/**
 * Navigator:
 * Helper class for screen navigation. Routes users to Buyer or Seller dashboards based on user role.
 */
public class Navigator {

    // 1st: Navigates to SellerDashboardActivity or BuyerDashboardActivity based on user role
    public static void goToDashboard(Activity from, String role) {
        Class<?> target = User.ROLE_SELLER.equals(role)
                ? SellerDashboardActivity.class
                : BuyerDashboardActivity.class;
        openAsNewStart(from, target);
    }

    // 2nd: Navigates to LoginActivity
    public static void goToLogin(Activity from) {
        openAsNewStart(from, LoginActivity.class);
    }

    // Switches to the buyer dashboard (any account can shop)
    public static void goToBuyerDashboard(Activity from) {
        openAsNewStart(from, BuyerDashboardActivity.class);
    }

    // Switches to the seller dashboard (callers check User.canSell() first)
    public static void goToSellerDashboard(Activity from) {
        openAsNewStart(from, SellerDashboardActivity.class);
    }

    // 3rd: Helper method to launch target activity as a fresh task and finish previous activity
    private static void openAsNewStart(Activity from, Class<?> target) {
        Intent intent = new Intent(from, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        from.startActivity(intent);
        from.finish();
    }
}
