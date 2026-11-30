package com.example.marketplace_app.utils;

import android.app.Activity;
import android.widget.Toast;

import com.example.marketplace_app.firebase.DataCallback;
import com.example.marketplace_app.firebase.FirebaseManager;
import com.example.marketplace_app.firebase.UserRepository;
import com.example.marketplace_app.models.User;

/**
 * RoleGuard:
 * Keeps accounts that have not started selling out of the seller screens. Every account can shop,
 * so there is no matching guard for the buyer screens.
 */
public class RoleGuard {

    // 1st: Reads the signed-in user's profile; if they cannot sell, explains and returns them to the buyer dashboard
    public static void requireSeller(Activity activity) {
        String uid = FirebaseManager.getInstance().getCurrentUid();
        if (uid == null) {
            Navigator.goToLogin(activity);
            return;
        }
        new UserRepository().getUser(uid, new DataCallback<User>() {
            @Override
            public void onSuccess(User user) {
                if (activity.isFinishing() || activity.isDestroyed()) {
                    return;
                }
                if (user == null || !user.canSell()) {
                    Toast.makeText(activity, "Start selling from the shop screen first", Toast.LENGTH_LONG).show();
                    Navigator.goToBuyerDashboard(activity);
                }
            }

            @Override
            public void onError(String message) {
                // Keep the screen: database rules, not this guard, protect the data
            }
        });
    }
}
