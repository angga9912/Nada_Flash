package id.nadaflash.app.data.local.entity

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

/**
 * Pelanggan. Satu pelanggan bisa punya banyak service (riwayat service).
 *
 * Catatan desain:
 * - [phone] disimpan HANYA angka (mis. "081234567890"); normalisasi dilakukan di repository.
 *   Format internasional untuk WhatsApp (62812...) dibuat saat dibutuhkan, bukan disimpan.
 * - [phone] sengaja TIDAK unik: dua anggota keluarga bisa berbagi satu nomor.
 * - Pelanggan yang sudah punya service tidak bisa dihapus (FK RESTRICT di service_orders)
 *   supaya riwayat dan laporan tidak rusak.
 */
@Entity(
    tableName = "customers",
    indices = [
        Index(value = ["name"]),
        Index(value = ["phone"])
    ]
)
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
