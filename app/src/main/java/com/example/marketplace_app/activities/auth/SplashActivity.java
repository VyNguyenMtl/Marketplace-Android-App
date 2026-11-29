package com.example.marketplace_app.activities.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.example.marketplace_app.R;

/**
 * SplashActivity:
 * Initial startup screen displaying the app branding logo for 2 seconds (2000 ms),
 * then automatically launching LoginActivity.
 */
public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_DELAY_MS = 2000;

    // 1st: Execution starts here when app opens
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash); // Inflates activity_splash.xml

        // 2nd: Schedule a 2-second delay on main UI thread before navigating to LoginActivity
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                // 3rd: Create Intent to open LoginActivity and finish SplashActivity
                Intent intent = new Intent(SplashActivity.this, SignupActivity.class);
                startActivity(intent);
                finish(); // Prevents user from returning to splash screen via Back button
            }
        }, SPLASH_DELAY_MS);
    }
}
