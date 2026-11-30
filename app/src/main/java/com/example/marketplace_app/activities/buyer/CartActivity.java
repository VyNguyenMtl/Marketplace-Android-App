package com.example.marketplace_app.activities.buyer;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.example.marketplace_app.BuildConfig;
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

import com.stripe.android.PaymentConfiguration;
import com.stripe.android.paymentsheet.PaymentSheet;
import com.stripe.android.paymentsheet.PaymentSheetResult;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * CartActivity:
 * Manages buyer cart items, quantity adjustments, Frankfurter live currency API conversion,
 * Stripe PaymentSheet credit card checkout, and saving completed orders to Firebase.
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

    // Currency Conversion State
    private String selectedCurrency = CurrencyService.BASE_CURRENCY;
    private double currentRate = 1.0;
    private boolean rateReady = true;
    private boolean placingOrder = false;

    // Stripe API Credentials & Endpoint (loaded from local.properties via BuildConfig)
    private String PublishableKey = BuildConfig.STRIPE_PUBLISHABLE_KEY;
    private String SecretKey = BuildConfig.STRIPE_SECRET_KEY;
    private String ClientSecretURL = "https://api.stripe.com/v1/payment_intents";

    private PaymentSheet paymentSheet;

    // UI View References
    private TextView emptyText, subtotalText, totalText;
    private View summaryPanel;
    private ProgressBar rateProgress;
    private Spinner currencySpinner;
    private MaterialButton placeOrderButton;

    // 1st: Execution starts here when Cart screen opens. Binds UI, initializes Stripe, sets click listeners.
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cart);
        WindowUtils.applyInsets(findViewById(R.id.main), findViewById(R.id.topBar));

        uid = FirebaseManager.getInstance().getCurrentUid();
        if (uid == null) {
            finish();
            return;
        }

        // Initialize Stripe PaymentSheet
        PaymentConfiguration.init(this, PublishableKey);
        paymentSheet = new PaymentSheet(this, this::onPaymentResult);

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

        // Place Order button listener -> launches Stripe checkout flow
        placeOrderButton.setOnClickListener(v -> {
            if (cartItems.isEmpty()) {
                Toast.makeText(CartActivity.this, "Your cart is empty", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!rateReady) {
                Toast.makeText(CartActivity.this, "Loading currency exchange rate...", Toast.LENGTH_SHORT).show();
                return;
            }
            String ownItem = findOwnItemName();
            if (ownItem != null) {
                Toast.makeText(CartActivity.this, "You cannot buy your own product. Remove \"" + ownItem
                        + "\" to check out.", Toast.LENGTH_LONG).show();
                return;
            }
            prepareStripeAndPay();
        });

        // Fetch buyer's name to record in order data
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

    // 2nd: Sets up RecyclerView adapter and item quantity change / deletion listeners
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

    // 3rd: Sets up dropdown Spinner for currency selection (CAD, USD, EUR, GBP, JPY)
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

    // 4th: Calls Frankfurter Currency API in background to get exchange rate for selected currency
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

    // 5th: Calculates cart subtotal in CAD and total in selected currency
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

    // Returns the name of a cart item listed by the signed-in user, or null when there is none
    private String findOwnItemName() {
        for (CartItem item : cartItems) {
            if (uid.equals(item.getSellerId())) {
                return item.getProductName();
            }
        }
        return null;
    }

    // 6th: Calculates order amount and triggers Stripe checkout via Volley
    private void prepareStripeAndPay() {
        double subtotal = 0;
        for (CartItem item : cartItems) {
            subtotal += item.getSubtotal();
        }
        double totalInSelectedCurrency = subtotal * currentRate;
        // Smallest currency unit (JPY has no cents); minimum 100 units, i.e. 1.00 or 100 yen
        long amountInCents = Math.max(100, CurrencyService.toMinorUnits(totalInSelectedCurrency, selectedCurrency));

        String amountStr = String.valueOf(amountInCents);
        String currencyStr = selectedCurrency.toLowerCase(Locale.ROOT);

        placingOrder = true;
        updateSummary();

        // Make Volley request to Stripe to create a PaymentIntent
        StringRequest request = new StringRequest(Request.Method.POST, ClientSecretURL, response -> {
            try {
                JSONObject object = new JSONObject(response);
                String clientSecret = object.getString("client_secret");
                Log.d("Stripe", "Client Secret created: " + clientSecret);

                // Launch Stripe PaymentSheet popup dialog directly
                paymentSheet.presentWithPaymentIntent(clientSecret, 
                        new PaymentSheet.Configuration("Marketplace App"));
            } catch (JSONException e) {
                placingOrder = false;
                updateSummary();
                Toast.makeText(CartActivity.this, "Error parsing client secret: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }, error -> {
            placingOrder = false;
            updateSummary();
            String errorDetails = "";
            if (error.networkResponse != null && error.networkResponse.data != null) {
                errorDetails = new String(error.networkResponse.data);
            }
            Log.e("Stripe", "Error fetching client secret: " + error.getMessage() + " | Response: " + errorDetails);
            Toast.makeText(CartActivity.this, "Stripe Error: " + (errorDetails.isEmpty() ? error.getMessage() : errorDetails), Toast.LENGTH_LONG).show();
        }) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                Map<String, String> headers = new HashMap<>();
                headers.put("Authorization", "Bearer " + SecretKey);
                headers.put("Stripe-Version", "2022-11-15");
                return headers;
            }

            @Override
            protected Map<String, String> getParams() throws AuthFailureError {
                Map<String, String> params = new HashMap<>();
                params.put("amount", amountStr);
                params.put("currency", currencyStr);
                params.put("automatic_payment_methods[enabled]", "true");
                return params;
            }
        };

        RequestQueue requestQueue = Volley.newRequestQueue(this);
        requestQueue.add(request);
    }

    // 11th: Step E - Callback handling Stripe PaymentSheet result
    private void onPaymentResult(PaymentSheetResult paymentSheetResult) {
        if (paymentSheetResult instanceof PaymentSheetResult.Completed) {
            Toast.makeText(this, "Payment Success!", Toast.LENGTH_SHORT).show();
            // Save completed order in Firebase Realtime Database
            saveOrderToFirebase();
        } else {
            placingOrder = false;
            updateSummary();
            Toast.makeText(this, "Payment Failed or Cancelled", Toast.LENGTH_SHORT).show();
        }
    }

    // 12th: Step F - Saves completed order to Firebase at /Orders/ and empties cart at /Carts/{buyerUid}
    private void saveOrderToFirebase() {
        orderRepository.placeOrders(uid, buyerName, new ArrayList<>(cartItems),
                selectedCurrency, currentRate, new DataCallback<Integer>() {
                    @Override
                    public void onSuccess(Integer orderCount) {
                        Toast.makeText(CartActivity.this, "Order placed successfully!", Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(CartActivity.this, OrdersActivity.class));
                        finish();
                    }

                    @Override
                    public void onError(String message) {
                        placingOrder = false;
                        updateSummary();
                        Toast.makeText(CartActivity.this, "Could not save order: " + message, Toast.LENGTH_LONG).show();
                    }
                });
    }

    // 13th: Starts live cart listener when screen becomes visible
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

    // 14th: Stops cart listener when screen stops to prevent memory leaks
    @Override
    protected void onStop() {
        super.onStop();
        if (uid != null) {
            cartRepository.stopListening(uid, cartListener);
        }
        cartListener = null;
    }
}
