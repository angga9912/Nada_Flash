package id.nadaflash.app.data.local.entity

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

/**
 * Master sparepart / stok.
 *
 * - [stock] adalah angka denormalisasi demi baca cepat. Setiap perubahannya WAJIB disertai
 *   satu baris di stock_movements dalam transaksi yang sama (diatur repository, Tahap 4),
 *   sehingga stok selalu bisa diaudit.
 * - [compatibility] teks bebas dipisah koma (mis. "Samsung A12, A13, M12"); dicari dengan LIKE.
 *   Cukup untuk skala toko kecil dan jauh lebih sederhana dari tabel relasi many-to-many.
 * - Stok menipis = stock <= [minStock].
 * - Sparepart tidak dihapus permanen, tetapi diarsip ([isActive] = false), karena riwayat
 *   service dan mutasi stok masih merujuknya.
 */
@Entity(
    tableName = "spareparts",
    indices = [
        Index(value = ["name"]),
        Index(value = ["category"])
    ]
)
data class SparepartEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String = "",
    val compatibility: String? = null,
    val buyPrice: Long = 0,
    val sellPrice: Long = 0,
    val stock: Int = 0,
    val minStock: Int = 2,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
