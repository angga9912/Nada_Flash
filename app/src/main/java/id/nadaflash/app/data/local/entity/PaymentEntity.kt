package id.nadaflash.app.data.local.entity

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import id.nadaflash.app.domain.model.PaymentMethod
import id.nadaflash.app.domain.model.PaymentType

/**
 * Satu kali pembayaran (DP, pelunasan, atau pengembalian) pada sebuah service.
 *
 * [amount] BERTANDA: positif untuk uang masuk, NEGATIF untuk [PaymentType.REFUND].
 * Dengan begitu jumlah terbayar dan pendapatan kas cukup memakai SUM(amount) tanpa CASE.
 * Validasi tanda dilakukan di repository (Tahap 4).
 *
 * Laporan "pendapatan" memakai dasar KAS: dihitung dari [paidAt] pembayaran,
 * bukan dari tanggal service selesai.
 */
@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = ServiceOrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["serviceOrderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["serviceOrderId"]),
        Index(value = ["paidAt"])
    ]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val serviceOrderId: Long,
    val type: PaymentType,
    val method: PaymentMethod,
    val amount: Long,
    val paidAt: Long = System.currentTimeMillis(),
    val note: String? = null
)
