plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.room3)
}

// Kunci tanda tangan rilis dibaca dari variabel lingkungan (diisi oleh GitHub Actions dari
// GitHub Secrets). Kuncinya tidak pernah masuk ke repo. Tanpa variabel ini, build rilis tetap
// jalan tetapi hasilnya tidak bertanda tangan.
// Variabel yang kosong dianggap tidak ada, karena GitHub Actions mengisinya dengan teks kosong.
val releaseKeystoreFile: String? =
    providers.environmentVariable("NADAFLASH_KEYSTORE_FILE").orNull?.takeIf { it.isNotBlank() }
val releaseKeystorePassword: String? =
    providers.environmentVariable("NADAFLASH_KEYSTORE_PASSWORD").orNull?.takeIf { it.isNotBlank() }
val releaseKeyAlias: String =
    providers.environmentVariable("NADAFLASH_KEY_ALIAS").orNull?.takeIf { it.isNotBlank() } ?: "nadaflash"

android {
    namespace = "id.nadaflash.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "id.nadaflash.app"
        minSdk = 26
        targetSdk = 37
        // CI mengisi versionCode dengan nomor build supaya tiap APK baru bisa dipasang di atas
        // yang lama. Android menolak pemasangan dengan versionCode yang lebih kecil.
        versionCode = providers.gradleProperty("nadaflash.versionCode").map { it.toInt() }.getOrElse(1)
        versionName = "1.0.0"
    }

    signingConfigs {
        if (releaseKeystoreFile != null && releaseKeystorePassword != null) {
            create("release") {
                storeFile = file(releaseKeystoreFile)
                storeType = "pkcs12"
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeystorePassword
            }
        }
    }

    buildTypes {
        release {
            // R8: mengecilkan dan mengacak kode supaya APK lebih kecil dan lebih cepat dimuat.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

// Skema Room diekspor ke app/schemas/ (WAJIB di-commit ke Git; dipakai untuk migrasi).
room3 {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    // Dasar AndroidX
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Compose + Material 3 (versi diatur BOM)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Navigasi
    implementation(libs.androidx.navigation.compose)

    // Hilt (KSP)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    // Room 3 (KSP) + SQLite bundel (versi SQLite sama di semua perangkat) + Paging
    implementation(libs.androidx.room3.runtime)
    implementation(libs.androidx.room3.paging)
    ksp(libs.androidx.room3.compiler)
    implementation(libs.androidx.sqlite.bundled)
    implementation(libs.androidx.paging.common)
    implementation(libs.androidx.paging.compose)

    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
}
