package com.example.marketplace_app.activities.seller;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.marketplace_app.R;

/**
 * SellerDashboardActivity:
 * Container screen for seller features (product management & seller orders).
 */
public class SellerDashboardActivity extends AppCompatActivity {

    // 1st: Execution starts here when seller logs in
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_seller_dashboard);
    }
}
