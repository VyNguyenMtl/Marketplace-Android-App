# Marketplace

An Android marketplace app where people browse products, fill a cart and pay by card. Accounts and data live in Firebase, and checkout runs through Stripe (test mode) with live currency conversion.

<p>
  <img src="docs/screenshots/login.png" width="180" alt="Login">
  <img src="docs/screenshots/signup.png" width="180" alt="Sign up">
  <img src="docs/screenshots/catalog.png" width="180" alt="Product catalog">
  <img src="docs/screenshots/detail.png" width="180" alt="Product details">
  <img src="docs/screenshots/cart.png" width="180" alt="Cart and checkout">
</p>

## Features on `main`
- Sign up, log in with auto-login, and password reset by email (Firebase Auth)
- Live product catalog with search, and a product detail page with a quantity picker
- Cart with live updates, and a choice of paying in CAD, USD, EUR, GBP or JPY using Frankfurter exchange rates
- Card payment with the Stripe PaymentSheet, then one order per seller and a buyer order history
- Seller dashboard with stats, a product editor and customer order management (confirm, ship, cancel)
- Every account can shop, and any buyer can start selling. Your own listings are marked and cannot be bought.

## Tech
Java, Android (minSdk 24), Firebase Authentication and Realtime Database, Stripe Android SDK, Volley, Material 3.

## Running it
1. Add your `app/google-services.json` from the Firebase console (Auth and Realtime Database). It is not in the repo.
2. Put Stripe **test** keys in `local.properties`:
   ```
   STRIPE_PUBLISHABLE_KEY=pk_test_...
   STRIPE_SECRET_KEY=sk_test_...
   ```
   The secret key is compiled into the app, so use test keys only.
3. Run `./gradlew installDebug`, or open the project in Android Studio.

## Authors
- Vy Nguyen ([@VyNguyenMtl](https://github.com/VyNguyenMtl))
- aoof ([@Aoof](https://github.com/Aoof))

## Who did what
- Vy: the buyer experience, including accounts, browsing, cart and checkout.
- aoof: the seller experience, including product listing, order management and account roles.
