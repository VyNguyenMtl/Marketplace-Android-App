package com.example.marketplace_app.activities.seller;

import android.content.Intent;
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
import com.example.marketplace_app.adapters.ProductAdapter;
import com.example.marketplace_app.api.CurrencyService;
import com.example.marketplace_app.firebase.DataCallback;
import com.example.marketplace_app.firebase.FirebaseManager;
import com.example.marketplace_app.firebase.OrderRepository;
import com.example.marketplace_app.firebase.ProductRepository;
import com.example.marketplace_app.firebase.UserRepository;
import com.example.marketplace_app.models.Order;
import com.example.marketplace_app.models.Product;
import com.example.marketplace_app.models.User;
import com.example.marketplace_app.utils.Navigator;
import com.example.marketplace_app.utils.RoleGuard;
import com.example.marketplace_app.utils.WindowUtils;
import com.google.firebase.database.ValueEventListener;

import java.util.List;

/**
 * SellerDashboardActivity:
 * Container screen for seller features. Shows summary stats (product count, pending orders,
 * revenue), the seller's own product list, and buttons to add a product or open customer orders.
 */
public class SellerDashboardActivity extends AppCompatActivity {

    private final FirebaseManager firebase = FirebaseManager.getInstance();
    private final ProductRepository productRepository = new ProductRepository();
    private final OrderRepository orderRepository = new OrderRepository();

    private String uid;
    private ValueEventListener productsListener;
    private ValueEventListener ordersListener;
    private ProductAdapter adapter;
    private TextView emptyText, statProducts, statPending, statRevenue;
    private ProgressBar progressBar;

    // 1st: Execution starts here - Applies insets, checks authentication, binds views and button listeners
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_seller_dashboard);
        WindowUtils.applyInsets(findViewById(R.id.main), findViewById(R.id.topBar));

        // Step A: Verify user is logged in
        uid = firebase.getCurrentUid();
        if (uid == null) {
            Navigator.goToLogin(this);
            return;
        }

        // Step A2: Only accounts that started selling may stay on this screen
        RoleGuard.requireSeller(this);

        // Step B: Fetch user name from Firebase Realtime Database and display "Hello, [Name]"
        TextView greetingText = findViewById(R.id.greetingText);
        new UserRepository().getUser(uid, new DataCallback<User>() {
            @Override
            public void onSuccess(User user) {
                if (user != null && user.getName() != null) {
                    greetingText.setText("Hello, " + user.getName());
                }
            }

            @Override
            public void onError(String message) {}
        });

        // Step C: Bind stats, list views and the product adapter (tap a row to edit that product)
        statProducts = findViewById(R.id.statProducts);
        statPending = findViewById(R.id.statPending);
        statRevenue = findViewById(R.id.statRevenue);
        emptyText = findViewById(R.id.emptyText);
        progressBar = findViewById(R.id.progressBar);

        adapter = new ProductAdapter(product -> {
            Intent intent = new Intent(this, ProductEditorActivity.class);
            intent.putExtra(ProductEditorActivity.EXTRA_PRODUCT_ID, product.getProductId());
            startActivity(intent);
        });
        RecyclerView recycler = findViewById(R.id.productsRecycler);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        // Step D: Wire Add product, Orders and Logout buttons
        findViewById(R.id.addProductButton).setOnClickListener(v ->
                startActivity(new Intent(this, ProductEditorActivity.class)));
        findViewById(R.id.ordersButton).setOnClickListener(v ->
                startActivity(new Intent(this, SellerOrdersActivity.class)));
        findViewById(R.id.shopButton).setOnClickListener(v -> Navigator.goToBuyerDashboard(this));
        findViewById(R.id.logoutButton).setOnClickListener(v -> {
            firebase.logout();
            getSharedPreferences("AppPrefs", MODE_PRIVATE).edit().clear().apply();
            Navigator.goToLogin(this);
        });
    }

    // 2nd: Starts live listeners for this seller's products and orders when the screen becomes visible
    @Override
    protected void onStart() {
        super.onStart();
        if (uid == null) {
            return;
        }

        productsListener = productRepository.listenToSellerProducts(uid, new DataCallback<List<Product>>() {
            @Override
            public void onSuccess(List<Product> products) {
                adapter.setProducts(products);
                statProducts.setText(String.valueOf(products.size()));
                progressBar.setVisibility(View.GONE);
                emptyText.setVisibility(products.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String message) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(SellerDashboardActivity.this, "Could not load products: " + message,
                        Toast.LENGTH_LONG).show();
            }
        });

        // Orders feed the Pending and Revenue stats only (cancelled orders are not counted as revenue)
        ordersListener = orderRepository.listenToSellerOrders(uid, new DataCallback<List<Order>>() {
            @Override
            public void onSuccess(List<Order> orders) {
                int pending = 0;
                double revenue = 0;
                for (Order order : orders) {
                    if (Order.STATUS_PENDING.equals(order.getStatus())) {
                        pending++;
                    }
                    if (!Order.STATUS_CANCELLED.equals(order.getStatus())) {
                        revenue += order.getTotalAmount();
                    }
                }
                statPending.setText(String.valueOf(pending));
                statRevenue.setText(CurrencyService.format(revenue, CurrencyService.BASE_CURRENCY));
            }

            @Override
            public void onError(String message) {
                Toast.makeText(SellerDashboardActivity.this, "Could not load orders: " + message,
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    // 3rd: Stops both live listeners when the screen is no longer visible
    @Override
    protected void onStop() {
        super.onStop();
        if (uid != null) {
            productRepository.stopListeningSellerProducts(uid, productsListener);
            orderRepository.stopListeningSellerOrders(uid, ordersListener);
        }
        productsListener = null;
        ordersListener = null;
    }
}
