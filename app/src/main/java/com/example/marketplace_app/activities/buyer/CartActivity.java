package com.example.marketplace_app.activities.buyer;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.marketplace_app.R;
import com.example.marketplace_app.adapters.CartAdapter;
import com.example.marketplace_app.api.CurrencyService;
import com.example.marketplace_app.firebase.CartRepository;
import com.example.marketplace_app.firebase.DataCallback;
import com.example.marketplace_app.firebase.FirebaseManager;
import com.example.marketplace_app.firebase.OrderRepository;
import com.example.marketplace_app.firebase.UserRepository;
import com.example.marketplace_app.models.CartItem;
import com.example.marketplace_app.models.User;
import com.example.marketplace_app.utils.WindowUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

/**
 * CartActivity:
 * Displays buyer's cart items, handles quantity updates and item removals,
 * integrates live Frankfurter Currency REST API for exchange rate conversion,
 * and places atomic multi-location orders.
 */
public class CartActivity extends AppCompatActivity {

    private final CartRepository cartRepository = new CartRepository();
    private final OrderRepository orderRepository = new OrderRepository();
    private final UserRepository userRepository = new UserRepository();

    private String uid;
    private String buyerName = "";
    private ValueEventListener cartListener;

    private final List<CartItem> cartItems = new ArrayList<>();
    private CartAdapter adapter;

    private String selectedCurrency = CurrencyService.BASE_CURRENCY;
    private double currentRate = 1.0;
    private boolean rateReady = true;
    private boolean placingOrder = false;

    private TextView emptyText, subtotalText, totalText;
    private View summaryPanel;
    private ProgressBar rateProgress;
    private Spinner currencySpinner;
    private MaterialButton placeOrderButton;

    // 1st: Binds views, sets up cart list adapter and currency dropdown spinner
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_cart);
        WindowUtils.applyInsets(findViewById(R.id.main), findViewById(R.id.topBar));

        uid = FirebaseManager.getInstance().getCurrentUid();
        if (uid == null) {
            finish();
            return;
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        emptyText = findViewById(R.id.emptyText);
        subtotalText = findViewById(R.id.subtotalText);
        totalText = findViewById(R.id.totalText);
        summaryPanel = findViewById(R.id.summaryPanel);
        rateProgress = findViewById(R.id.rateProgress);
        currencySpinner = findViewById(R.id.currencySpinner);
        placeOrderButton = findViewById(R.id.placeOrderButton);

        setupCartList();
        setupCurrencySpinner();
        placeOrderButton.setOnClickListener(v -> placeOrder());

        // Fetch buyer's name for order record
        userRepository.getUser(uid, new DataCallback<User>() {
            @Override
            public void onSuccess(User user) {
                if (user != null && user.getName() != null) {
                    buyerName = user.getName();
                }
            }

            @Override
            public void onError(String message) {}
        });
    }

    // 2nd: Sets up RecyclerView adapter and quantity modification / item removal callbacks
    private void setupCartList() {
        adapter = new CartAdapter(new CartAdapter.CartListener() {
            @Override
            public void onQuantityChanged(CartItem item, int newQuantity) {
                cartRepository.updateQuantity(uid, item.getProductId(), newQuantity);
            }

            @Override
            public void onRemove(CartItem item) {
                cartRepository.removeItem(uid, item.getProductId());
            }
        });
        RecyclerView recycler = findViewById(R.id.cartRecycler);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);
    }

    // 3rd: Sets up currency Spinner dropdown (CAD, USD, EUR, GBP, JPY)
    private void setupCurrencySpinner() {
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, CurrencyService.SUPPORTED_CURRENCIES);
        currencySpinner.setAdapter(spinnerAdapter);

        currencySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedCurrency = CurrencyService.SUPPORTED_CURRENCIES[position];
                loadRate(selectedCurrency);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    // 4th: Calls live Frankfurter REST API via CurrencyService to fetch exchange rate
    private void loadRate(String currency) {
        rateReady = false;
        rateProgress.setVisibility(View.VISIBLE);
        updateSummary();

        CurrencyService.getRate(currency, new CurrencyService.RateCallback() {
            @Override
            public void onRate(double rate) {
                if (!currency.equals(selectedCurrency)) {
                    return;
                }
                currentRate = rate;
                rateReady = true;
                rateProgress.setVisibility(View.GONE);
                updateSummary();
            }

            @Override
            public void onError(String message) {
                if (!currency.equals(selectedCurrency)) {
                    return;
                }
                Toast.makeText(CartActivity.this, message + ". Using CAD instead.",
                        Toast.LENGTH_LONG).show();
                currencySpinner.setSelection(0);
            }
        });
    }

    // 5th: Recalculates subtotal in CAD and converted total in selected currency
    private void updateSummary() {
        double subtotal = 0;
        for (CartItem item : cartItems) {
            subtotal += item.getSubtotal();
        }

        subtotalText.setText(CurrencyService.format(subtotal, CurrencyService.BASE_CURRENCY));
        totalText.setText(rateReady
                ? CurrencyService.format(subtotal * currentRate, selectedCurrency)
                : "...");

        boolean hasItems = !cartItems.isEmpty();
        summaryPanel.setVisibility(hasItems ? View.VISIBLE : View.GONE);
        emptyText.setVisibility(hasItems ? View.GONE : View.VISIBLE);
        placeOrderButton.setEnabled(hasItems && rateReady && !placingOrder);
    }

    // 6th: Places order in Firebase Orders node and clears cart via OrderRepository
    private void placeOrder() {
        if (cartItems.isEmpty() || !rateReady) {
            return;
        }
        placingOrder = true;
        updateSummary();

        orderRepository.placeOrders(uid, buyerName, new ArrayList<>(cartItems),
                selectedCurrency, currentRate, new DataCallback<Integer>() {
                    @Override
                    public void onSuccess(Integer orderCount) {
                        Toast.makeText(CartActivity.this, "Order placed!",
                                Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(CartActivity.this, OrdersActivity.class));
                        finish();
                    }

                    @Override
                    public void onError(String message) {
                        placingOrder = false;
                        updateSummary();
                        Toast.makeText(CartActivity.this,
                                "Could not place order: " + message, Toast.LENGTH_LONG).show();
                    }
                });
    }

    // 7th: Starts live cart listener when screen becomes visible
    @Override
    protected void onStart() {
        super.onStart();
        if (uid == null) {
            return;
        }
        cartListener = cartRepository.listenToCart(uid, new DataCallback<List<CartItem>>() {
            @Override
            public void onSuccess(List<CartItem> items) {
                cartItems.clear();
                cartItems.addAll(items);
                adapter.setItems(items);
                updateSummary();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(CartActivity.this, "Could not load cart: " + message,
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    // 8th: Stops cart listener when screen stops to avoid memory leaks
    @Override
    protected void onStop() {
        super.onStop();
        if (uid != null) {
            cartRepository.stopListening(uid, cartListener);
        }
        cartListener = null;
    }
}
