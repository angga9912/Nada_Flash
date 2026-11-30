package id.nadaflash.app.data.local.entity

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import id.nadaflash.app.domain.model.StockMovementType

/**
 * Buku mutasi stok (audit trail). Mencatat restock, pemakaian di service, pengembalian,
 * dan penyesuaian manual.
 *
 * [quantityChange] BERTANDA: +10 untuk restock 10 pcs, -1 untuk dipakai satu service.
 * [unitCost] diisi pada restock (harga beli per unit saat itu).
 * [serviceOrderId] diisi bila mutasi berasal dari sebuah service; bila service itu dihapus
 * nilainya menjadi null (SET_NULL) agar riwayat stok tetap utuh.
 */
@Entity(
    tableName = "stock_movements",
    foreignKeys = [
        ForeignKey(
            entity = SparepartEntity::class,
            parentColumns = ["id"],
            childColumns = ["sparepartId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ServiceOrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["serviceOrderId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["sparepartId", "createdAt"]),
        Index(value = ["serviceOrderId"])
    ]
)
data class StockMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sparepartId: Long,
    val type: StockMovementType,
    val quantityChange: Int,
    val unitCost: Long? = null,
    val supplier: String? = null,
    val serviceOrderId: Long? = null,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
