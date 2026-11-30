package com.example.marketplace_app.activities.seller;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.marketplace_app.R;
import com.example.marketplace_app.firebase.DataCallback;
import com.example.marketplace_app.firebase.FirebaseManager;
import com.example.marketplace_app.firebase.ProductRepository;
import com.example.marketplace_app.models.Product;
import com.example.marketplace_app.utils.RoleGuard;
import com.example.marketplace_app.utils.ValidationUtils;
import com.example.marketplace_app.utils.WindowUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Locale;

/**
 * ProductEditorActivity:
 * Lets a seller create a new product, or edit / delete one of their own.
 * Opened without extras to add a product, or with EXTRA_PRODUCT_ID to edit an existing one.
 */
public class ProductEditorActivity extends AppCompatActivity {

    public static final String EXTRA_PRODUCT_ID = "extra_product_id";

    private final ProductRepository productRepository = new ProductRepository();

    private String uid;
    private Product editingProduct; // null while adding a new product

    private TextInputLayout nameLayout, descriptionLayout, priceLayout;
    private TextInputEditText nameInput, descriptionInput, priceInput;
    private MaterialButton saveButton, deleteButton;

    // 1st: Execution starts here - Binds views and decides between add mode and edit mode
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_product_editor);
        WindowUtils.applyInsets(findViewById(R.id.main), findViewById(R.id.topBar));

        uid = FirebaseManager.getInstance().getCurrentUid();
        if (uid == null) {
            finish();
            return;
        }

        RoleGuard.requireSeller(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        nameLayout = findViewById(R.id.nameLayout);
        descriptionLayout = findViewById(R.id.descriptionLayout);
        priceLayout = findViewById(R.id.priceLayout);
        nameInput = findViewById(R.id.nameInput);
        descriptionInput = findViewById(R.id.descriptionInput);
        priceInput = findViewById(R.id.priceInput);
        saveButton = findViewById(R.id.saveButton);
        deleteButton = findViewById(R.id.deleteButton);

        saveButton.setOnClickListener(v -> save());
        deleteButton.setOnClickListener(v -> confirmDelete());

        // Edit mode: load the product, otherwise stay in add mode
        String productId = getIntent().getStringExtra(EXTRA_PRODUCT_ID);
        if (productId != null) {
            toolbar.setTitle(R.string.title_edit_product);
            saveButton.setEnabled(false);
            loadProduct(productId);
        }
    }

    // 2nd: Reads the product from Firebase and fills the form, refusing products owned by someone else
    private void loadProduct(String productId) {
        productRepository.getProduct(productId, new DataCallback<Product>() {
            @Override
            public void onSuccess(Product loaded) {
                if (loaded == null || !uid.equals(loaded.getSellerId())) {
                    Toast.makeText(ProductEditorActivity.this,
                            "This product is not available", Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                editingProduct = loaded;
                nameInput.setText(loaded.getProductName());
                descriptionInput.setText(loaded.getDescription());
                priceInput.setText(String.format(Locale.US, "%.2f", loaded.getPrice()));
                saveButton.setEnabled(true);
                deleteButton.setVisibility(View.VISIBLE);
            }

            @Override
            public void onError(String message) {
                Toast.makeText(ProductEditorActivity.this,
                        "Could not load product: " + message, Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    // 3rd: Validates the form, then creates or updates the product
    private void save() {
        String name = textOf(nameInput);
        String description = textOf(descriptionInput);
        double price = parsePrice(textOf(priceInput));

        // Validate fields
        nameLayout.setError(null);
        descriptionLayout.setError(null);
        priceLayout.setError(null);
        boolean valid = true;
        if (!ValidationUtils.isNotEmpty(name)) {
            nameLayout.setError("Enter a product name");
            valid = false;
        }
        if (!ValidationUtils.isNotEmpty(description)) {
            descriptionLayout.setError("Enter a description");
            valid = false;
        }
        if (price <= 0) {
            priceLayout.setError("Enter a price greater than 0");
            valid = false;
        }
        if (!valid) {
            return;
        }

        setBusy(true);
        if (editingProduct == null) {
            Product product = new Product(null, name, description, price, uid);
            productRepository.addProduct(product, new DataCallback<String>() {
                @Override
                public void onSuccess(String productId) {
                    done("Product added");
                }

                @Override
                public void onError(String message) {
                    fail(message);
                }
            });
        } else {
            editingProduct.setProductName(name);
            editingProduct.setDescription(description);
            editingProduct.setPrice(price);
            productRepository.updateProduct(editingProduct, new DataCallback<Void>() {
                @Override
                public void onSuccess(Void data) {
                    done("Product updated");
                }

                @Override
                public void onError(String message) {
                    fail(message);
                }
            });
        }
    }

    // 4th: Asks the seller to confirm before the product is deleted
    private void confirmDelete() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.btn_delete_product)
                .setMessage("This removes the product from the marketplace. This cannot be undone.")
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> delete())
                .show();
    }

    // 5th: Deletes the product being edited
    private void delete() {
        if (editingProduct == null) {
            return;
        }
        setBusy(true);
        productRepository.deleteProduct(editingProduct.getProductId(), new DataCallback<Void>() {
            @Override
            public void onSuccess(Void data) {
                done("Product deleted");
            }

            @Override
            public void onError(String message) {
                fail(message);
            }
        });
    }

    // 6th: Helpers for busy state, results and input parsing
    private void setBusy(boolean busy) {
        saveButton.setEnabled(!busy);
        deleteButton.setEnabled(!busy);
    }

    private void done(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        finish();
    }

    private void fail(String message) {
        setBusy(false);
        Toast.makeText(this, "Could not save: " + message, Toast.LENGTH_LONG).show();
    }

    private String textOf(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }

    // Returns 0 for empty or invalid input, and rounds to cents
    private double parsePrice(String text) {
        if (TextUtils.isEmpty(text)) {
            return 0;
        }
        try {
            return Math.round(Double.parseDouble(text) * 100.0) / 100.0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
