package com.example.marketplace_app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.marketplace_app.R;
import com.example.marketplace_app.api.CurrencyService;
import com.example.marketplace_app.models.CartItem;

import java.util.ArrayList;
import java.util.List;

/**
 * CartAdapter:
 * Binds the buyer's list of CartItems to the RecyclerView in CartActivity.
 */
public class CartAdapter extends RecyclerView.Adapter<CartAdapter.ViewHolder> {

    // Interface callback to report quantity adjustments and item removals back to CartActivity
    public interface CartListener {
        void onQuantityChanged(CartItem item, int newQuantity);
        void onRemove(CartItem item);
    }

    private final List<CartItem> items = new ArrayList<>();
    private final CartListener listener;

    // 1st: Constructor accepting CartListener callback
    public CartAdapter(CartListener listener) {
        this.listener = listener;
    }

    // 2nd: Updates the adapter's item list and refreshes the RecyclerView
    public void setItems(List<CartItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    // 3rd: Inflates ONE cart row layout from item_cart.xml
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_cart, parent, false);
        return new ViewHolder(view);
    }

    // 4th: Binds item name, unit price, quantity, and subtotal to row views at position
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        CartItem item = items.get(position);
        holder.nameText.setText(item.getProductName());
        holder.unitPriceText.setText(CurrencyService.format(item.getPrice(), CurrencyService.BASE_CURRENCY) + " each");
        holder.quantityText.setText(String.valueOf(item.getQuantity()));
        holder.subtotalText.setText(CurrencyService.format(item.getSubtotal(), CurrencyService.BASE_CURRENCY));

        // Wire click listeners for + / - / remove buttons
        holder.plusButton.setOnClickListener(v -> {
            if (item.getQuantity() < CartItem.MAX_QUANTITY) {
                listener.onQuantityChanged(item, item.getQuantity() + 1);
            }
        });
        holder.minusButton.setOnClickListener(v -> {
            if (item.getQuantity() > 1) {
                listener.onQuantityChanged(item, item.getQuantity() - 1);
            }
        });
        holder.removeButton.setOnClickListener(v -> listener.onRemove(item));
    }

    // 5th: Returns total number of items in cart
    @Override
    public int getItemCount() {
        return items.size();
    }

    // ViewHolder class holding references to item_cart.xml views
    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView nameText, unitPriceText, quantityText, subtotalText;
        final View plusButton, minusButton, removeButton;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            nameText = itemView.findViewById(R.id.cartItemName);
            unitPriceText = itemView.findViewById(R.id.cartItemUnitPrice);
            quantityText = itemView.findViewById(R.id.cartItemQuantity);
            subtotalText = itemView.findViewById(R.id.cartItemSubtotal);
            plusButton = itemView.findViewById(R.id.cartPlusButton);
            minusButton = itemView.findViewById(R.id.cartMinusButton);
            removeButton = itemView.findViewById(R.id.cartRemoveButton);
        }
    }
}
