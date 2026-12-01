package id.nadaflash.app.data.local.relation

import androidx.room3.Embedded
import androidx.room3.Relation
import id.nadaflash.app.data.local.entity.CustomerEntity
import id.nadaflash.app.data.local.entity.PaymentEntity
import id.nadaflash.app.data.local.entity.ServiceLogEntity
import id.nadaflash.app.data.local.entity.ServiceOrderEntity
import id.nadaflash.app.data.local.entity.ServicePartEntity
import id.nadaflash.app.data.local.entity.ServicePhotoEntity

/**
 * Satu service lengkap beserta semua data turunannya, untuk layar Detail Service,
 * nota, dan pesan WhatsApp. Dimuat dalam SATU transaksi oleh ServiceOrderDao.observeDetail().
 *
 * Catatan: Room tidak menjamin urutan list relasi. Urutkan di ViewModel bila perlu
 * (mis. logs.sortedByDescending { it.createdAt }).
 *
 * Properti turunan di bawah adalah RUMUS UANG tunggal untuk sisi aplikasi; query daftar
 * (konstanta LIST_SELECT di ServiceOrderDao.kt) memakai rumus SQL yang setara.
 */
data class ServiceOrderDetail(
    @Embedded val order: ServiceOrderEntity,

    @Relation(parentColumns = ["customerId"], entityColumns = ["id"])
    val customer: CustomerEntity,

    @Relation(parentColumns = ["id"], entityColumns = ["serviceOrderId"])
    val photos: List<ServicePhotoEntity>,

    @Relation(parentColumns = ["id"], entityColumns = ["serviceOrderId"])
    val logs: List<ServiceLogEntity>,

    @Relation(parentColumns = ["id"], entityColumns = ["serviceOrderId"])
    val parts: List<ServicePartEntity>,

    @Relation(parentColumns = ["id"], entityColumns = ["serviceOrderId"])
    val payments: List<PaymentEntity>
) {
    /** Total harga jual sparepart yang terpasang. */
    val partsTotal: Long get() = parts.sumOf { it.quantity * it.sellPrice }

    /** Total tagihan = jasa + sparepart - diskon. */
    val totalCost: Long get() = order.laborCost + partsTotal - order.discount

    /** Uang yang sudah diterima (DP + pelunasan - pengembalian). */
    val totalPaid: Long get() = payments.sumOf { it.amount }

    /** Sisa yang harus dibayar pelanggan (bisa negatif bila kelebihan bayar). */
    val balanceDue: Long get() = totalCost - totalPaid

    /** Laba service = jasa + (harga jual - harga beli sparepart) - diskon. */
    val profit: Long
        get() = order.laborCost + parts.sumOf { it.quantity * (it.sellPrice - it.buyPrice) } - order.discount
}
