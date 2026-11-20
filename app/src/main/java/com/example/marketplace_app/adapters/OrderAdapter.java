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
import com.example.marketplace_app.models.Order;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * OrderAdapter:
 * Binds an order list to a RecyclerView. Buyers see a read-only list (OrdersActivity); when an
 * OnStatusActionListener is given (SellerOrdersActivity) each row also shows the buyer's name and
 * buttons for the next allowed status.
 */
public class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.ViewHolder> {

    // Called when a seller taps a status button (Confirm / Mark shipped / Cancel order)
    public interface OnStatusActionListener {
        void onStatusAction(Order order, String newStatus);
    }

    private final List<Order> orders = new ArrayList<>();
    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("MMM d, yyyy  h:mm a", Locale.getDefault());
    private final OnStatusActionListener statusListener; // null = read-only buyer mode

    // Buyer mode: read-only rows
    public OrderAdapter() {
        this(null);
    }

    // Seller mode: rows show the buyer and status action buttons
    public OrderAdapter(OnStatusActionListener statusListener) {
        this.statusListener = statusListener;
    }

    // 1st: Updates the order list and refreshes the UI
    public void setOrders(List<Order> newOrders) {
        orders.clear();
        orders.addAll(newOrders);
        notifyDataSetChanged();
    }

    // 2nd: Inflates ONE order row card from item_order.xml
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_order, parent, false);
        return new ViewHolder(view);
    }

    // 3rd: Binds order ID, date, status, item list, and formatted total amounts to row views
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Order order = orders.get(position);

        // Display short 6-character ID
        String id = order.getOrderId() == null ? "" : order.getOrderId();
        String shortId = id.length() > 6 ? id.substring(0, 6) : id;
        holder.orderIdText.setText("Order #" + shortId.toUpperCase(Locale.ROOT));
        holder.dateText.setText(dateFormat.format(new Date(order.getCreatedAt())));
        holder.statusText.setText(order.getStatus());

        // Format items list string (e.g. "2 x Lamp\n1 x Headphones")
        StringBuilder lines = new StringBuilder();
        if (order.getItems() != null) {
            for (CartItem item : order.getItems()) {
                if (lines.length() > 0) {
                    lines.append("\n");
                }
                lines.append(item.getQuantity()).append(" x ").append(item.getProductName());
            }
        }
        holder.itemsText.setText(lines.toString());

        // Format total in CAD plus payment currency
        String total = "Total: " + CurrencyService.format(order.getTotalAmount(),
                CurrencyService.BASE_CURRENCY);
        if (order.getCurrency() != null
                && !CurrencyService.BASE_CURRENCY.equals(order.getCurrency())) {
            total += "\nPaid in " + CurrencyService.format(order.getTotalInCurrency(),
                    order.getCurrency());
        }
        holder.totalText.setText(total);

        // Seller mode: show who ordered and the buttons for the next allowed statuses
        if (statusListener == null) {
            holder.buyerText.setVisibility(View.GONE);
            holder.actionsRow.setVisibility(View.GONE);
            return;
        }
        String buyer = order.getBuyerName() == null ? "Unknown buyer" : order.getBuyerName();
        holder.buyerText.setText("Buyer: " + buyer);
        holder.buyerText.setVisibility(View.VISIBLE);

        String[] next = Order.nextStatuses(order.getStatus());
        holder.actionsRow.setVisibility(next.length == 0 ? View.GONE : View.VISIBLE);
        bindAction(holder.primaryAction, order, next.length > 0 ? next[0] : null);
        bindAction(holder.secondaryAction, order, next.length > 1 ? next[1] : null);
    }

    // Shows one status button (or hides it when there is no status for it)
    private void bindAction(MaterialButton button, Order order, String newStatus) {
        if (newStatus == null) {
            button.setVisibility(View.GONE);
            return;
        }
        button.setVisibility(View.VISIBLE);
        button.setText(actionLabel(newStatus));
        button.setOnClickListener(v -> statusListener.onStatusAction(order, newStatus));
    }

    // Button text for moving an order to the given status
    private int actionLabel(String newStatus) {
        if (Order.STATUS_CONFIRMED.equals(newStatus)) {
            return R.string.action_confirm;
        }
        if (Order.STATUS_SHIPPED.equals(newStatus)) {
            return R.string.action_ship;
        }
        return R.string.action_cancel;
    }

    // 4th: Returns total count of orders
    @Override
    public int getItemCount() {
        return orders.size();
    }

    // ViewHolder class holding references to item_order.xml views
    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView orderIdText, dateText, statusText, itemsText, totalText, buyerText;
        final View actionsRow;
        final MaterialButton primaryAction, secondaryAction;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            orderIdText = itemView.findViewById(R.id.orderId);
            dateText = itemView.findViewById(R.id.orderDate);
            statusText = itemView.findViewById(R.id.orderStatus);
            itemsText = itemView.findViewById(R.id.orderItems);
            totalText = itemView.findViewById(R.id.orderTotal);
            buyerText = itemView.findViewById(R.id.orderBuyer);
            actionsRow = itemView.findViewById(R.id.orderActions);
            primaryAction = itemView.findViewById(R.id.actionPrimary);
            secondaryAction = itemView.findViewById(R.id.actionSecondary);
        }
    }
}
