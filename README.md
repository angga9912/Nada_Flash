# Nada Flash.id

Aplikasi Android manajemen toko service HP (satu pengguna, 100% offline).
Kotlin · Jetpack Compose · Material 3 · MVVM + Repository · Room 3 · Hilt · Coroutines/Flow.

## Build APK lewat GitHub Actions (tanpa Android Studio)

1. Push ke branch `main` (atau buka tab **Actions → Build APK → Run workflow**).
2. Tunggu job selesai (±5–10 menit pertama, lebih cepat setelah cache terbentuk).
3. Buka run yang berhasil → bagian **Artifacts** → unduh `NadaFlash-debug-apk`.
4. Ekstrak zip-nya, kirim `app-debug.apk` ke HP, lalu pasang
   (izinkan "Pasang dari sumber tidak dikenal" bila diminta).

APK ini versi **debug**. APK rilis bertanda tangan disiapkan di Tahap 6.

## Build di komputer

Butuh JDK 17 dan Android SDK (platform 37). Dari Android Studio: buka folder proyek lalu **Run**.
Dari terminal:

```
./gradlew assembleDebug        # APK di app/build/outputs/apk/debug/
./gradlew testDebugUnitTest    # unit test
```

## Struktur

```
app/src/main/java/id/nadaflash/app/
├── NadaFlashApp.kt, MainActivity.kt
├── di/            modul Hilt (database + DAO)
├── domain/        enum & utilitas murni (tanpa Android)
├── data/local/    Room: entity, DAO, relasi, database
└── ui/            tema, navigasi, layar
docs/SKEMA_DATABASE.md   penjelasan skema & aturan bisnis
```

## Tahap pengerjaan

1. ✅ Skema database
2. ✅ Setup proyek, tema, navigasi, DI
3. ⏳ Pelanggan + service order + status
4. ⏳ Sparepart/stok + pembayaran
5. ⏳ Nota/WhatsApp, dashboard & laporan
6. ⏳ Backup/restore, pengujian, APK rilis
