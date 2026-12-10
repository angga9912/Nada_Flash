package id.nadaflash.app.domain.util

import id.nadaflash.app.domain.model.PaymentType
import id.nadaflash.app.domain.model.ServiceStatus

/**
 * Aturan pembayaran service sebagai fungsi murni (tanpa database) agar mudah diuji.
 *
 * Nominal di database BERTANDA: uang masuk positif, pengembalian negatif. Layar dan
 * repository menerima nominal biasa (positif) lalu memberi tanda lewat [signed].
 * Aturan emasnya: uang yang sudah diterima (jumlah semua pembayaran) tidak pernah negatif.
 */
object PaymentRules {

    /** Pembayaran tidak boleh bertanggal di masa depan; selisih jam perangkat yang wajar dimaafkan. */
    const val FUTURE_TOLERANCE_MILLIS: Long = 60_000L

    /** Batas wajar satu nominal (Rp 100 miliar) agar penjumlahan tidak pernah meluap. */
    const val MAX_AMOUNT: Long = 100_000_000_000L

    const val ORDER_NOT_FOUND_MESSAGE = "Service tidak ditemukan."
    const val NOT_FOUND_MESSAGE = "Pembayaran tidak ditemukan."
    const val REFUND_TOO_MUCH_MESSAGE = "Pengembalian tidak boleh melebihi uang yang sudah diterima."
    const val DELETE_BLOCKED_MESSAGE =
        "Pembayaran ini tidak bisa dihapus karena pengembalian sudah dicatat. Hapus pengembaliannya dulu."

    /** Nominal bertanda untuk disimpan: pengembalian negatif, selainnya positif. */
    fun signed(type: PaymentType, amount: Long): Long = if (type == PaymentType.REFUND) -amount else amount

    /** Memeriksa nominal (yang diketik, positif) dan tanggal bayar. */
    fun validate(amount: Long, paidAt: Long, now: Long) {
        require(amount > 0) { "Nominal harus lebih dari 0." }
        require(amount <= MAX_AMOUNT) { "Nominal terlalu besar." }
        require(paidAt <= now + FUTURE_TOLERANCE_MILLIS) { "Tanggal pembayaran tidak boleh di masa depan." }
    }

    /** Jenis yang paling mungkin dipilih: sesudah pekerjaan selesai biasanya pelunasan, sebelumnya DP. */
    fun defaultType(status: ServiceStatus): PaymentType =
        if (status == ServiceStatus.DONE || status == ServiceStatus.PICKED_UP) {
            PaymentType.SETTLEMENT
        } else {
            PaymentType.DOWN_PAYMENT
        }

    /** Nominal usulan di dialog: pelunasan = sisa tagihan; DP dan pengembalian diisi pemilik. */
    fun suggestedAmount(type: PaymentType, balanceDue: Long): Long =
        if (type == PaymentType.SETTLEMENT) balanceDue.coerceAtLeast(0) else 0

    /** Batas atas yang masuk akal untuk pengembalian: uang yang sudah diterima. */
    fun maxRefund(totalPaid: Long): Long = totalPaid.coerceAtLeast(0)

    /** Kelebihan pelunasan terhadap sisa tagihan; 0 bila pas atau kurang. Hanya peringatan. */
    fun settlementExcess(amount: Long, balanceDue: Long): Long =
        (amount - balanceDue.coerceAtLeast(0)).coerceAtLeast(0)
}
