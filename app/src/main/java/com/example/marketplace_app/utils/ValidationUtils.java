package com.example.marketplace_app.utils;

import android.util.Patterns;

/**
 * ValidationUtils:
 * Helper class providing static methods for validating user inputs on Sign Up and Login forms.
 */
public class ValidationUtils {

    // Minimum password length required by Firebase Authentication
    public static final int MIN_PASSWORD_LENGTH = 6;

    // 1st: Checks if input text is non-null and not empty after trimming whitespace
    public static boolean isNotEmpty(String text) {
        return text != null && !text.trim().isEmpty();
    }

    // 2nd: Validates if email format matches standard email regex pattern
    public static boolean isValidEmail(String email) {
        return isNotEmpty(email) && Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches();
    }

    // 3rd: Validates if password meets minimum length requirement
    public static boolean isValidPassword(String password) {
        return password != null && password.length() >= MIN_PASSWORD_LENGTH;
    }

    // 4th: Validates if password and confirm password match exactly
    public static boolean passwordsMatch(String password, String confirm) {
        return password != null && password.equals(confirm);
    }
}
