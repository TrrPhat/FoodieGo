plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val apiUrl = providers.gradleProperty("foodiegoApiUrl").orElse("http://127.0.0.1:3000").get()
require(apiUrl.matches(Regex("https?://[a-zA-Z0-9.:-]+"))) {
    "foodiegoApiUrl phải là HTTP(S) origin hợp lệ, không chứa path hoặc thông tin đăng nhập."
}

val requestedTasks = gradle.startParameter.taskNames.joinToString(" ")
if (requestedTasks.contains("Release", ignoreCase = false)) {
    require(apiUrl.startsWith("https://")) {
        "Bản build release yêu cầu backend HTTPS: truyền -PfoodiegoApiUrl=https://api-domain-cua-ban"
    }
}

android {
    namespace = "com.app.foodiego"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.app.foodiego"
        minSdk = 30
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"
        buildConfigField("String", "API_BASE_URL", "\"$apiUrl\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.maplibre.android)
    implementation(libs.okhttp)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
