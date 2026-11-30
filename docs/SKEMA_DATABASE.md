# Nada Flash.id — Skema Database (Tahap 1)

Room 3.0 (`androidx.room3`), satu file SQLite `nada_flash.db`, 12 tabel.

## 1. Struktur proyek (satu modul `app`)

```
app/src/main/java/id/nadaflash/app/
├── NadaFlashApp.kt, MainActivity.kt            ← Tahap 2
├── di/                                          ← Tahap 2 (modul Hilt)
├── domain/
│   ├── model/   ServiceStatus.kt, Enums.kt      ← Tahap 1 ✅
│   └── util/    ServiceNumber.kt                ← Tahap 1 ✅
├── data/
│   ├── local/
│   │   ├── NadaFlashDatabase.kt                 ← Tahap 1 ✅
│   │   ├── entity/    (12 entity)               ← Tahap 1 ✅
│   │   ├── relation/  ServiceOrderDetail, ListProjections  ← Tahap 1 ✅
│   │   └── dao/       (12 DAO)                  ← Tahap 1 ✅
│   └── repository/                              ← Tahap 3-5 (aturan bisnis + transaksi)
└── ui/
    ├── theme/, navigation/                      ← Tahap 2
    └── home/ service/ customer/ stock/ report/ settings/   ← Tahap 3-6
```

Alur data: `UI (Compose) → ViewModel → Repository → DAO → Room`.
ViewModel tidak pernah menyentuh DAO langsung.

## 2. Relasi antar tabel

```mermaid
erDiagram
    customers ||--o{ service_orders : "punya (RESTRICT)"
    service_orders ||--o{ service_photos : "foto (CASCADE)"
    service_orders ||--o{ service_logs : "riwayat (CASCADE)"
    service_orders ||--o{ service_parts : "sparepart terpakai (CASCADE)"
    service_orders ||--o{ payments : "pembayaran (CASCADE)"
    spareparts |o--o{ service_parts : "sumber, opsional (RESTRICT)"
    spareparts ||--o{ stock_movements : "mutasi stok (CASCADE)"
    service_orders |o--o{ stock_movements : "asal, opsional (SET NULL)"
```

Tabel berdiri sendiri: `phone_models` (saran merek/tipe), `number_sequences` (penghitung
nomor service), `shop_profile` (1 baris), `message_templates` (template WhatsApp).

## 3. Ringkasan tabel

| Tabel | Isi | Hal penting |
|---|---|---|
| `customers` | Nama, no. HP, catatan | No. HP tidak unik; tidak bisa dihapus bila punya service |
| `service_orders` | Penerimaan service | Status terkini + tanggal selesai/diambil + garansi |
| `service_photos` | Foto kondisi HP | Hanya path relatif; file ada di `filesDir/photos` |
| `service_logs` | Riwayat status + catatan | Append-only |
| `service_parts` | Sparepart terpasang | Snapshot nama/harga beli/harga jual; `sparepartId` null = beli luar |
| `payments` | DP, pelunasan, refund | `amount` bertanda (refund negatif) |
| `spareparts` | Master stok | Diarsip (`isActive=false`), bukan dihapus |
| `stock_movements` | Buku mutasi stok | Setiap perubahan stok = 1 baris |
| `phone_models` | Kamus merek/tipe | Collation NOCASE, `usageCount` untuk urutan saran |
| `number_sequences` | Urutan nomor per hari | Kunci `SRV-yyyyMMdd`; nomor tidak dipakai ulang |
| `shop_profile` | Profil toko + S&K | Singleton id=1, ikut backup |
| `message_templates` | Template WA | Baris tak ada = pakai default di kode |

## 4. Konvensi

- Uang: `Long` Rupiah utuh (tanpa desimal). Waktu: epoch millisecond UTC.
- Enum disimpan sebagai teks nama konstanta; jangan di-rename setelah ada data.
- Dihitung, tidak disimpan: total tagihan = `jasa + Σ(qty × harga jual) − diskon`;
  terbayar = `Σ payments.amount`; sisa = total − terbayar;
  laba service = `jasa + Σ(qty × (jual − beli)) − diskon`.
- Query manual hanya memakai fitur SQLite lama (minSdk 26 = SQLite 3.18):
  tanpa `ON CONFLICT DO UPDATE`, `RETURNING`, atau window function.
- Fungsi DAO di Room 3 wajib `suspend`, kecuali yang mengembalikan `Flow`/`PagingSource`.

## 5. Aturan bisnis yang akan ditegakkan repository (Tahap 3–4)

Semua dalam **satu transaksi** agar data tidak setengah-tersimpan.

- **Service baru**: ambil nomor (`NumberSequenceDao.next`) → insert order → log `RECEIVED` →
  payment `DOWN_PAYMENT` bila DP > 0 → simpan foto → catat tipe HP ke `phone_models`.
- **Ubah status**: update `status` + insert log. `DONE` mengisi `completedAt`;
  `PICKED_UP` mengisi `pickedUpAt` dan `warrantyEndsAt = pickedUpAt + warrantyDays`.
- **Pasang sparepart** (dari stok): insert `service_parts` + `adjustStock(−qty)` +
  mutasi `USED_IN_SERVICE`. **Lepas/ganti**: kebalikannya (`RETURNED_FROM_SERVICE`).
- **Restock**: `adjustStock(+qty)` + mutasi `RESTOCK` (+ opsional perbarui harga beli terakhir).
- **Pembayaran**: validasi tanda `amount` sesuai `type`.
- **Hapus service**: kembalikan stok sparepart, hapus file foto, lalu hapus baris order.

## 6. Performa untuk 10.000+ data

- Daftar service/pelanggan/stok memakai **Paging 3** dan proyeksi ringan (`ServiceListItem`,
  `CustomerListItem`), jadi hanya satu halaman yang dimuat ke memori.
- Indeks pada semua kolom foreign key, `status+createdAt`, `createdAt`, `imei`,
  `warrantyEndsAt`, `phone`, `name`.
- Pencarian memakai `LIKE '%…%'` (tidak memakai indeks, tetapi pindai ±10.000 baris hanya
  beberapa milidetik). Jika kelak terasa lambat, ganti ke tabel FTS.

## 7. Verifikasi cepat di Android Studio (opsional sebelum Tahap 2)

Gradle lengkap (version catalog, Hilt, Compose) dibuat di Tahap 2. Jika ingin langsung mengecek
bahwa semua query lolos validasi Room sekarang:

1. Buat proyek baru **Empty Activity (Compose)**: nama `Nada Flash.id`, package
   `id.nadaflash.app`, Minimum SDK 26.
2. Salin folder `domain/` dan `data/` dari zip ke `app/src/main/java/id/nadaflash/app/`.
3. Tambahkan ke Gradle:

```kotlin
// build.gradle.kts (root)
plugins {
    id("com.google.devtools.ksp") version "<versi KSP yang cocok dengan Kotlin proyek>" apply false
    id("androidx.room3") version "3.0.3" apply false
}

// app/build.gradle.kts
plugins {
    id("com.google.devtools.ksp")
    id("androidx.room3")
}

room3 { schemaDirectory("$projectDir/schemas") }

dependencies {
    implementation("androidx.room3:room3-runtime:3.0.3")
    implementation("androidx.room3:room3-paging:3.0.3")
    ksp("androidx.room3:room3-compiler:3.0.3")
    implementation("androidx.paging:paging-common:3.5.2")
}
```

4. **Build → Make Project**. Room memeriksa seluruh SQL saat kompilasi; bila lolos,
   file `app/schemas/.../1.json` terbentuk — itulah skema versi 1 (commit ke Git).
