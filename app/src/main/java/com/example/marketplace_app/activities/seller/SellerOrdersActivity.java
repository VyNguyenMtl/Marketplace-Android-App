package com.example.marketplace_app.activities.seller;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.marketplace_app.R;
import com.example.marketplace_app.adapters.OrderAdapter;
import com.example.marketplace_app.firebase.DataCallback;
import com.example.marketplace_app.firebase.FirebaseManager;
import com.example.marketplace_app.firebase.OrderRepository;
import com.example.marketplace_app.models.Order;
import com.example.marketplace_app.utils.RoleGuard;
import com.example.marketplace_app.utils.WindowUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.database.ValueEventListener;

import java.util.Collections;
import java.util.List;

/**
 * SellerOrdersActivity:
 * Shows the orders placed for this seller's products (newest first) and lets the seller
 * move each one forward: PENDING -> CONFIRMED -> SHIPPED, or CANCELLED.
 */
public class SellerOrdersActivity extends AppCompatActivity {

    private final OrderRepository orderRepository = new OrderRepository();

    private String uid;
    private ValueEventListener ordersListener;
    private OrderAdapter adapter;
    private TextView emptyText;
    private ProgressBar progressBar;

    // 1st: Execution starts here - Binds views, toolbar navigation, and the seller-mode order adapter
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_seller_orders);
        WindowUtils.applyInsets(findViewById(R.id.main), findViewById(R.id.topBar));

        uid = FirebaseManager.getInstance().getCurrentUid();
        if (uid == null) {
            finish();
            return;
        }

        RoleGuard.requireSeller(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        emptyText = findViewById(R.id.emptyText);
        progressBar = findViewById(R.id.progressBar);

        adapter = new OrderAdapter(this::onStatusAction);
        RecyclerView recycler = findViewById(R.id.ordersRecycler);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);
    }

    // 2nd: Starts the live seller order listener when the activity becomes visible
    @Override
    protected void onStart() {
        super.onStart();
        if (uid == null) {
            return;
        }
        ordersListener = orderRepository.listenToSellerOrders(uid, new DataCallback<List<Order>>() {
            @Override
            public void onSuccess(List<Order> orders) {
                Collections.sort(orders, (a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
                adapter.setOrders(orders);
                progressBar.setVisibility(View.GONE);
                emptyText.setVisibility(orders.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String message) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(SellerOrdersActivity.this, "Could not load orders: " + message,
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    // 3rd: Stops the live listener when the activity stops
    @Override
    protected void onStop() {
        super.onStop();
        if (uid != null) {
            orderRepository.stopListeningSellerOrders(uid, ordersListener);
        }
        ordersListener = null;
    }

    // 4th: Called when a status button is tapped; cancelling asks for confirmation first
    private void onStatusAction(Order order, String newStatus) {
        if (Order.STATUS_CANCELLED.equals(newStatus)) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.action_cancel)
                    .setMessage("The buyer will see this order as cancelled. This cannot be undone.")
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(android.R.string.ok, (dialog, which) -> updateStatus(order, newStatus))
                    .show();
        } else {
            updateStatus(order, newStatus);
        }
    }

    // 5th: Writes the new status to Firebase; the live listener refreshes the list
    private void updateStatus(Order order, String newStatus) {
        orderRepository.updateOrderStatus(order.getOrderId(), newStatus, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void data) {
                Toast.makeText(SellerOrdersActivity.this, "Order " + newStatus.toLowerCase(),
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(SellerOrdersActivity.this, "Could not update order: " + message,
                        Toast.LENGTH_LONG).show();
            }
        });
    }
}
