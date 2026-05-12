plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.example.ro"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.ro"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        val apiBaseUrlRaw = (
            System.getenv("API_BASE_URL")
                ?: (project.findProperty("API_BASE_URL") as String?)
                ?: "https://ruralops-platform-production.up.railway.app/"
            ).trim()

        val apiBaseUrl = if (apiBaseUrlRaw.endsWith("/")) apiBaseUrlRaw else "$apiBaseUrlRaw/"

        val workerMlBaseUrlRaw = (
            System.getenv("WORKER_ML_BASE_URL")
                ?: (project.findProperty("WORKER_ML_BASE_URL") as String?)
                ?: "https://ruralops.onrender.com/"
            ).trim()

        val workerMlBaseUrl = if (workerMlBaseUrlRaw.endsWith("/")) {
            workerMlBaseUrlRaw
        } else {
            "$workerMlBaseUrlRaw/"
        }

        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
        buildConfigField("String", "WORKER_ML_BASE_URL", "\"$workerMlBaseUrl\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        buildConfig = true
    }

    androidResources {
        noCompress += "tflite"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}




configurations.all {
    resolutionStrategy {
        force("androidx.annotation:annotation-experimental:1.4.1")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    implementation("androidx.fragment:fragment-ktx:1.8.1")
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    implementation("androidx.viewpager2:viewpager2:1.1.0")

    // Retrofit + Gson
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")

    // OkHttp + Logging
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // lifecycleScope (for lifecycleScope.launch {})
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.2")

    // Image loading
    implementation("io.coil-kt:coil:2.6.0")

    // On-device LiteRT / TensorFlow Lite inference
    implementation(libs.litert)
}
