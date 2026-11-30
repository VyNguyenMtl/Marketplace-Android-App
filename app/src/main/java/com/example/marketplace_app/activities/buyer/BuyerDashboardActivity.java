package com.example.marketplace_app.activities.buyer;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.marketplace_app.R;
import com.example.marketplace_app.firebase.DataCallback;
import com.example.marketplace_app.firebase.FirebaseManager;
import com.example.marketplace_app.firebase.UserRepository;
import com.example.marketplace_app.models.User;
import com.example.marketplace_app.utils.Navigator;
import com.example.marketplace_app.utils.WindowUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * BuyerDashboardActivity:
 * Container screen for buyer functionality. Hosts ProductListFragment in the middle,
 * displays user greeting at top, and provides Cart, Orders, and Logout buttons.
 * Every account can shop; the top-bar Sell button opens the seller dashboard, or lets the
 * account start selling first.
 */
public class BuyerDashboardActivity extends AppCompatActivity {

    private final FirebaseManager firebase = FirebaseManager.getInstance();
    private final UserRepository userRepository = new UserRepository();

    private String uid;
    private User currentUser;
    private MaterialButton sellButton;

    // 1st: Execution starts here - Applies insets, checks authentication, sets greeting and button listeners
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_buyer_dashboard);
        WindowUtils.applyInsets(findViewById(R.id.main), findViewById(R.id.topBar));

        // Step A: Verify user is logged in
        uid = firebase.getCurrentUid();
        if (uid == null) {
            Navigator.goToLogin(this);
            return;
        }

        // Step B: Fetch user from Firebase Realtime Database, display "Hello, [Name]" and label the Sell button
        TextView greetingText = findViewById(R.id.greetingText);
        sellButton = findViewById(R.id.sellButton);
        sellButton.setOnClickListener(v -> onSellButtonClicked());
        userRepository.getUser(uid, new DataCallback<User>() {
            @Override
            public void onSuccess(User user) {
                if (user == null) {
                    return;
                }
                currentUser = user;
                if (user.getName() != null) {
                    greetingText.setText("Hello, " + user.getName());
                }
                sellButton.setText(user.canSell() ? R.string.btn_seller_dashboard : R.string.btn_start_selling);
                sellButton.setVisibility(View.VISIBLE);
            }

            @Override
            public void onError(String message) {}
        });

        // Step C: Wire navigation button listeners for Cart, Orders, and Logout
        findViewById(R.id.cartButton).setOnClickListener(v ->
                startActivity(new Intent(this, CartActivity.class)));
        findViewById(R.id.ordersButton).setOnClickListener(v ->
                startActivity(new Intent(this, OrdersActivity.class)));
        findViewById(R.id.logoutButton).setOnClickListener(v -> {
            firebase.logout();
            getSharedPreferences("AppPrefs", MODE_PRIVATE).edit().clear().apply();
            Navigator.goToLogin(this);
        });
    }

    // 2nd: Opens the seller dashboard, or asks to turn this buyer account into a seller first
    private void onSellButtonClicked() {
        if (currentUser == null) {
            return;
        }
        if (currentUser.canSell()) {
            Navigator.goToSellerDashboard(this);
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.btn_start_selling)
                .setMessage(R.string.msg_start_selling)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.btn_start_selling, (dialog, which) -> becomeSeller())
                .show();
    }

    // 3rd: Saves the SELLER role on this account, then opens the seller dashboard
    private void becomeSeller() {
        sellButton.setEnabled(false);
        userRepository.updateRole(uid, User.ROLE_SELLER, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void data) {
                Navigator.goToSellerDashboard(BuyerDashboardActivity.this);
            }

            @Override
            public void onError(String message) {
                sellButton.setEnabled(true);
                Toast.makeText(BuyerDashboardActivity.this, "Could not start selling: " + message,
                        Toast.LENGTH_LONG).show();
            }
        });
    }
}
