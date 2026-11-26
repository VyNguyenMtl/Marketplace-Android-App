package com.example.marketplace_app.utils;

import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * WindowUtils:
 * Helper class for handling Edge-To-Edge system bar insets (status bar & navigation bar padding).
 */
public class WindowUtils {

    // 1st: Applies top and bottom window insets to padding so UI elements do not overlap system bars
    public static void applyInsets(View root, View topBar) {
        final int topBarPaddingTop = topBar.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            topBar.setPadding(topBar.getPaddingLeft(), topBarPaddingTop + bars.top,
                    topBar.getPaddingRight(), topBar.getPaddingBottom());
            return insets;
        });
    }
}
