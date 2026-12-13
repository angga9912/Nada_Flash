package id.nadaflash.app.data.local.relation

import id.nadaflash.app.domain.model.PaymentMethod
import id.nadaflash.app.domain.model.PaymentType

/**
 * Proyeksi ringan untuk Laporan (hasil agregat query, bukan entity). Semua uang dalam Rupiah utuh.
 * Tidak ada perubahan skema Room: semuanya dihitung dari tabel yang sudah ada.
 */

/** Uang masuk dan uang kembali (pengembalian) pada satu periode, menurut tanggal bayar. */
data class PaymentTotals(
    /** Jumlah semua pembayaran positif. */
    val received: Long,
    /** Jumlah semua pengembalian, disimpan sebagai angka POSITIF. */
    val refunded: Long,
    val paymentCount: Int
) {
    /** Pendapatan kas bersih. */
    val net: Long get() = received - refunded
}

/** Total bersih per metode bayar (pengembalian sudah mengurangi). */
data class MethodTotal(
    val method: PaymentMethod,
    val total: Long
)

/** Satu pembayaran mentah, hanya waktu dan nominal, untuk dikelompokkan per hari atau bulan. */
data class PaymentTime(
    val paidAt: Long,
    val amount: Long
)

/**
 * Hasil service yang DIAMBIL pada periode (laba dihitung saat barang sudah diserahkan).
 * Memakai harga beli/jual yang tersimpan pada tiap sparepart service, jadi tetap benar
 * walau harga di master sparepart sudah berubah.
 */
data class RealizedTotals(
    val serviceCount: Int,
    /** Jasa dikurangi diskon. */
    val laborNet: Long,
    /** Penjualan sparepart (harga jual). */
    val partsSell: Long,
    /** Modal sparepart (harga beli). */
    val partsCost: Long
) {
    /** Omzet = jasa bersih + penjualan sparepart (sama dengan total tagihan). */
    val revenue: Long get() = laborNet + partsSell

    /** Laba kotor = omzet dikurangi modal sparepart. */
    val grossProfit: Long get() = revenue - partsCost

    /** Persentase laba terhadap omzet; null bila omzet nol atau negatif. */
    val marginPercent: Double? get() = if (revenue > 0) grossProfit * 100.0 / revenue else null
}

/** Jumlah service yang masuk, selesai, dan diambil pada periode. */
data class ActivityCounts(
    val received: Int,
    val completed: Int,
    val pickedUp: Int
)

/** Pemakaian satu jenis sparepart pada service yang diambil dalam periode. */
data class PartUsage(
    val name: String,
    val totalQuantity: Int,
    val revenue: Long,
    val cost: Long
)

/** Jumlah service masuk per merek HP. */
data class BrandCount(
    val brand: String,
    val total: Int
)

/** Satu baris pembayaran lengkap untuk ekspor. */
data class PaymentExportRow(
    val paidAt: Long,
    val serviceNumber: String,
    val customerName: String,
    val type: PaymentType,
    val method: PaymentMethod,
    val amount: Long,
    val note: String?
)

/** Satu baris service yang diambil pada periode, untuk ekspor. */
data class ServiceReportRow(
    val serviceNumber: String,
    val customerName: String,
    val brand: String,
    val model: String,
    val createdAt: Long,
    val pickedUpAt: Long,
    val laborCost: Long,
    val discount: Long,
    val partsSell: Long,
    val partsCost: Long
) {
    /** Total tagihan: jasa - diskon + sparepart. */
    val revenue: Long get() = laborCost - discount + partsSell
    val profit: Long get() = revenue - partsCost
}
