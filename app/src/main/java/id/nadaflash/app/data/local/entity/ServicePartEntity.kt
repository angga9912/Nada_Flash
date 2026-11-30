package id.nadaflash.app.data.local.entity

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

/**
 * Sparepart yang dipakai pada satu service.
 *
 * [name], [buyPrice], dan [sellPrice] adalah SNAPSHOT saat sparepart dipasang, sehingga
 * laporan laba tetap benar walau harga di master sparepart berubah di kemudian hari.
 *
 * [sparepartId] boleh null = sparepart "beli luar" (dibeli khusus untuk service ini,
 * tidak ada di master stok). Untuk baris seperti itu stok TIDAK dikurangi.
 * Sparepart master yang pernah terpakai tidak bisa dihapus permanen (FK RESTRICT);
 * gunakan arsip (isActive = false).
 */
@Entity(
    tableName = "service_parts",
    foreignKeys = [
        ForeignKey(
            entity = ServiceOrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["serviceOrderId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SparepartEntity::class,
            parentColumns = ["id"],
            childColumns = ["sparepartId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["serviceOrderId"]),
        Index(value = ["sparepartId"])
    ]
)
data class ServicePartEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val serviceOrderId: Long,
    val sparepartId: Long? = null,
    val name: String,
    val quantity: Int = 1,
    val buyPrice: Long = 0,
    val sellPrice: Long = 0,
    val createdAt: Long = System.currentTimeMillis()
)
