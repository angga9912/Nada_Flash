package id.nadaflash.app.data.repository

import id.nadaflash.app.data.local.dao.PaymentWorkflowDao
import id.nadaflash.app.domain.model.PaymentMethod
import id.nadaflash.app.domain.model.PaymentType
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pembayaran service: DP, pelunasan, dan pengembalian. Nominal yang diterima di sini positif;
 * pengembalian disimpan negatif oleh DAO. Masukan tidak valid ditolak dengan
 * [IllegalArgumentException] berpesan Indonesia. Aturannya ada di
 * [id.nadaflash.app.domain.util.PaymentRules].
 */
@Singleton
class PaymentRepository @Inject constructor(
    private val dao: PaymentWorkflowDao
) {
    /** Catat pembayaran; [paidAt] null = sekarang. Mengembalikan id pembayaran. */
    suspend fun record(
        orderId: Long,
        type: PaymentType,
        method: PaymentMethod,
        amount: Long,
        paidAt: Long? = null,
        note: String? = null,
        now: Long = System.currentTimeMillis()
    ): Long = dao.record(
        orderId = orderId,
        type = type,
        method = method,
        amount = amount,
        paidAt = paidAt ?: now,
        note = note?.trim()?.takeIf { it.isNotEmpty() },
        now = now
    )

    /** Hapus pembayaran yang salah catat. */
    suspend fun remove(paymentId: Long, now: Long = System.currentTimeMillis()) =
        dao.remove(paymentId, now)
}
