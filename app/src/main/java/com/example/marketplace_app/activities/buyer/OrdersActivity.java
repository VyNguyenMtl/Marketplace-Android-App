package com.example.marketplace_app.activities.buyer;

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
import com.example.marketplace_app.utils.WindowUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.database.ValueEventListener;

import java.util.Collections;
import java.util.List;

/**
 * OrdersActivity:
 * Displays the buyer's order history sorted newest-first.
 */
public class OrdersActivity extends AppCompatActivity {

    private final OrderRepository orderRepository = new OrderRepository();

    private String uid;
    private ValueEventListener ordersListener;
    private OrderAdapter adapter;
    private TextView emptyText;
    private ProgressBar progressBar;

    // 1st: Execution starts here - Binds views, toolbar navigation, and RecyclerView adapter
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_orders);
        WindowUtils.applyInsets(findViewById(R.id.main), findViewById(R.id.topBar));

        uid = FirebaseManager.getInstance().getCurrentUid();
        if (uid == null) {
            finish();
            return;
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        emptyText = findViewById(R.id.emptyText);
        progressBar = findViewById(R.id.progressBar);

        adapter = new OrderAdapter();
        RecyclerView recycler = findViewById(R.id.ordersRecycler);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);
    }

    // 2nd: Starts live Firebase order listener when activity becomes visible
    @Override
    protected void onStart() {
        super.onStart();
        if (uid == null) {
            return;
        }
        ordersListener = orderRepository.listenToBuyerOrders(uid, new DataCallback<List<Order>>() {
            @Override
            public void onSuccess(List<Order> orders) {
                // Sort order list newest-first based on createdAt timestamp
                Collections.sort(orders, (a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
                adapter.setOrders(orders);
                progressBar.setVisibility(View.GONE);
                emptyText.setVisibility(orders.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String message) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(OrdersActivity.this, "Could not load orders: " + message,
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    // 3rd: Stops live listener when activity stops
    @Override
    protected void onStop() {
        super.onStop();
        if (uid != null) {
            orderRepository.stopListening(uid, ordersListener);
        }
        ordersListener = null;
    }
}
