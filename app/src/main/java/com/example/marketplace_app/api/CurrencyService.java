package com.example.marketplace_app.api;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * External API: Frankfurter (free, no API key) gives live exchange rates.
 * Example request:  https://api.frankfurter.dev/v1/latest?base=CAD&symbols=USD
 * Example answer:   {"amount":1.0,"base":"CAD","date":"2026-11-03","rates":{"USD":0.72}}
 *
 * Android does not allow network calls on the main (UI) thread, so we run the call
 * on a background thread and then post the result back to the main thread.
 */
public class CurrencyService {

    /** Prices in Firebase are stored in this currency. */
    public static final String BASE_CURRENCY = "CAD";

    /** Currencies the buyer can choose to pay in. */
    public static final String[] SUPPORTED_CURRENCIES = {"CAD", "USD", "EUR", "GBP", "JPY"};

    private static final String API_URL = "https://api.frankfurter.dev/v1/latest";

    private static final ExecutorService executor = Executors.newSingleThreadExecutor();
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface RateCallback {
        void onRate(double rate);

        void onError(String message);
    }

    /** Gets "1 CAD = ? targetCurrency". */
    public static void getRate(String targetCurrency, RateCallback callback) {
        if (BASE_CURRENCY.equals(targetCurrency)) {
            callback.onRate(1.0); // no need to call the API
            return;
        }

        executor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(API_URL + "?base=" + BASE_CURRENCY + "&symbols=" + targetCurrency);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(8000);

                if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                    throw new Exception("Server error " + connection.getResponseCode());
                }

                StringBuilder body = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        body.append(line);
                    }
                }

                double rate = new JSONObject(body.toString())
                        .getJSONObject("rates")
                        .getDouble(targetCurrency);

                mainHandler.post(() -> callback.onRate(rate));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError("Could not load exchange rate"));
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    /** Stripe wants the smallest currency unit: cents for most currencies, whole yen for JPY (zero-decimal). */
    public static long toMinorUnits(double amount, String currency) {
        return "JPY".equals(currency) ? Math.round(amount) : Math.round(amount * 100);
    }

    /** 12.5, "USD" -> "12.50 USD" */
    public static String format(double amount, String currency) {
        return String.format(Locale.US, "%.2f %s", amount, currency);
    }
}
