package com.example.marketplace_app.activities.buyer;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.marketplace_app.R;
import com.example.marketplace_app.api.CurrencyService;
import com.example.marketplace_app.firebase.CartRepository;
import com.example.marketplace_app.firebase.DataCallback;
import com.example.marketplace_app.firebase.FirebaseManager;
import com.example.marketplace_app.firebase.ProductRepository;
import com.example.marketplace_app.models.CartItem;
import com.example.marketplace_app.models.Product;
import com.example.marketplace_app.utils.WindowUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

/**
 * ProductDetailActivity:
 * Displays full product details (Name, Price, Description) and allows buyers
 * to adjust quantity (+ / -) and add the item to their shopping cart.
 */
public class ProductDetailActivity extends AppCompatActivity {

    public static final String EXTRA_PRODUCT_ID = "extra_product_id";

    private final CartRepository cartRepository = new CartRepository();

    private Product product;
    private int quantity = 1;

    private TextView nameText, priceText, descriptionText, quantityText, ownListingText;
    private View quantityLabel, quantityRow;
    private MaterialButton addToCartButton;

    // 1st: Execution starts here - Binds views, receives product ID from Intent, loads product details
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_product_detail);
        WindowUtils.applyInsets(findViewById(R.id.main), findViewById(R.id.topBar));

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        nameText = findViewById(R.id.detailName);
        priceText = findViewById(R.id.detailPrice);
        descriptionText = findViewById(R.id.detailDescription);
        quantityText = findViewById(R.id.quantityText);
        addToCartButton = findViewById(R.id.addToCartButton);
        ownListingText = findViewById(R.id.ownListingText);
        quantityLabel = findViewById(R.id.quantityLabel);
        quantityRow = findViewById(R.id.quantityRow);

        // Wire quantity adjustments and Add to Cart button
        findViewById(R.id.minusButton).setOnClickListener(v -> changeQuantity(-1));
        findViewById(R.id.plusButton).setOnClickListener(v -> changeQuantity(1));
        addToCartButton.setOnClickListener(v -> addToCart());

        // Extract product ID passed from ProductListFragment
        String productId = getIntent().getStringExtra(EXTRA_PRODUCT_ID);
        if (productId == null) {
            finish();
            return;
        }
        loadProduct(productId);
    }

    // 2nd: Reads product details from Firebase at /Products/{productId}
    private void loadProduct(String productId) {
        new ProductRepository().getProduct(productId, new DataCallback<Product>() {
            @Override
            public void onSuccess(Product loaded) {
                if (loaded == null) {
                    Toast.makeText(ProductDetailActivity.this,
                            "This product is no longer available", Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                product = loaded;
                nameText.setText(loaded.getProductName());
                priceText.setText(CurrencyService.format(loaded.getPrice(), CurrencyService.BASE_CURRENCY));
                descriptionText.setText(loaded.getDescription());
                if (isOwnListing(loaded)) {
                    // Sellers can browse their own listings but cannot buy them
                    quantityLabel.setVisibility(View.GONE);
                    quantityRow.setVisibility(View.GONE);
                    addToCartButton.setVisibility(View.GONE);
                    ownListingText.setVisibility(View.VISIBLE);
                } else {
                    addToCartButton.setEnabled(true);
                }
            }

            @Override
            public void onError(String message) {
                Toast.makeText(ProductDetailActivity.this,
                        "Could not load product: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }

    // 3rd: Adjusts selected quantity count between 1 and 99
    private void changeQuantity(int change) {
        int newQuantity = quantity + change;
        if (newQuantity < 1 || newQuantity > CartItem.MAX_QUANTITY) {
            return;
        }
        quantity = newQuantity;
        quantityText.setText(String.valueOf(quantity));
    }

    // Helper: true when the signed-in user is the seller of this product
    private boolean isOwnListing(Product candidate) {
        String uid = FirebaseManager.getInstance().getCurrentUid();
        return uid != null && uid.equals(candidate.getSellerId());
    }

    // 4th: Saves the selected product and quantity into buyer's cart at /Carts/{buyerUid}/{productId}
    private void addToCart() {
        String uid = FirebaseManager.getInstance().getCurrentUid();
        if (product == null || uid == null || isOwnListing(product)) {
            return;
        }

        addToCartButton.setEnabled(false);
        CartItem item = new CartItem(product.getProductId(), product.getProductName(),
                product.getPrice(), product.getSellerId(), quantity);

        cartRepository.addToCart(uid, item, new DataCallback<Void>() {
            @Override
            public void onSuccess(Void data) {
                Toast.makeText(ProductDetailActivity.this, "Added to cart",
                        Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onError(String message) {
                addToCartButton.setEnabled(true);
                Toast.makeText(ProductDetailActivity.this,
                        "Could not add to cart: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }
}
