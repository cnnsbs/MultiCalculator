plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// 버전: CI(GitHub Actions)에서 환경 변수로 넣어 줌, 로컬 빌드는 기본값 사용
// Version: injected by CI (GitHub Actions) through environment variables; local builds use the defaults
val appVersionName: String = System.getenv("VERSION_NAME") ?: (findProperty("appVersion") as String? ?: "1.0")
val appVersionCode: Int = System.getenv("VERSION_CODE")?.toIntOrNull() ?: 1

// 릴리스 서명 키: 저장소에 넣지 않고 CI 비밀값(Secrets)으로만 전달
// Release signing key: never committed, only passed in through CI secrets
val releaseKeystore: String? = System.getenv("SIGNING_KEYSTORE_FILE")?.takeIf { file(it).exists() }

android {
    namespace = "com.example.multicalc"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.multicalc"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName
    }

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("SIGNING_STORE_PASSWORD")
                keyAlias = System.getenv("SIGNING_KEY_ALIAS")
                keyPassword = System.getenv("SIGNING_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // 서명 키가 없으면 디버그 키로 서명해서 설치는 되게 함 (README 참고)
            // Without a release key, fall back to the debug key so the APK still installs (see README)
            signingConfig = if (releaseKeystore != null) signingConfigs.getByName("release")
            else signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.04.00")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.1")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
