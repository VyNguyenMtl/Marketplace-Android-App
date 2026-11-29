import java.util.Properties

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localProperties.load(localPropertiesFile.inputStream())
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.example.marketplace_app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.marketplace_app"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val publishableKey = localProperties.getProperty("STRIPE_PUBLISHABLE_KEY") ?: ""
        val secretKey = localProperties.getProperty("STRIPE_SECRET_KEY") ?: ""

        buildConfigField("String", "STRIPE_PUBLISHABLE_KEY", "\"$publishableKey\"")
        buildConfigField("String", "STRIPE_SECRET_KEY", "\"$secretKey\"")
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.database)

    implementation(libs.stripe.android)
    implementation(libs.volley)

    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
    implementation("com.stripe:stripe-android:23.23.0")
}