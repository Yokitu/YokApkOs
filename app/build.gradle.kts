plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "com.yokitu.yokapkos"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.yokitu.yokapkos"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "0.3.0"
        // CI 会传 -PbuildTag=b<run>-<sha>，装到手机上能在「关于」里看到，方便确认是不是新版
        val buildTag = (project.findProperty("buildTag") as String?) ?: "local"
        buildConfigField("String", "BUILD_TAG", "\"$buildTag\"")
        vectorDrawables { useSupportLibrary = true }
    }

    // 固定签名：仓库里 ci/release.jks（由 ci/release-keystore.b64 解出来）签所有版本，
    // 这样新包能直接覆盖安装，不用每次卸载重装。
    signingConfigs {
        create("releaseKey") {
            val store = rootProject.file("ci/release.jks")
            if (store.exists()) {
                storeFile = store
                storePassword = System.getenv("KEYSTORE_PASSWORD") ?: "yokituos"
                keyAlias = System.getenv("KEY_ALIAS") ?: "yokitu"
                keyPassword = System.getenv("KEY_PASSWORD") ?: "yokituos"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            val store = rootProject.file("ci/release.jks")
            signingConfig = if (store.exists()) {
                signingConfigs.getByName("releaseKey")
            } else {
                // 本地没放 keystore 时退回 debug 签名，只影响本地调试
                signingConfigs.getByName("debug")
            }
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
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")

    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
