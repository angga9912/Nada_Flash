// Build file tingkat proyek: hanya mendeklarasikan plugin (versi diatur di gradle/libs.versions.toml).
//
// Catatan AGP 9: Kotlin sudah "built-in", jadi plugin org.jetbrains.kotlin.android
// TIDAK dipakai lagi. Plugin Compose compiler tetap dideklarasikan karena versinya
// mengikuti versi Kotlin.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.room3) apply false
}
