package id.nadaflash.app.data.local.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import id.nadaflash.app.data.local.entity.PaymentEntity
import id.nadaflash.app.data.local.entity.ServiceOrderEntity
import id.nadaflash.app.domain.model.PaymentMethod
import id.nadaflash.app.domain.model.PaymentType
import id.nadaflash.app.domain.util.PaymentRules

/**
 * Mencatat dan menghapus pembayaran sebagai transaksi. Pemeriksaan "uang yang sudah diterima
 * tidak boleh negatif" dilakukan di dalam transaksi yang sama dengan penulisannya.
 *
 * Abstract class agar bisa diuji dengan turunan palsu di memori (pola yang sama dengan
 * [StockDao]). Aturannya ada di [PaymentRules]; kesalahan di sini adalah
 * [IllegalArgumentException] berpesan Indonesia.
 */
@Dao
abstract class PaymentWorkflowDao {

    @Query("SELECT * FROM service_orders WHERE id = :id")
    abstract suspend fun getOrder(id: Long): ServiceOrderEntity?

    @Query("UPDATE service_orders SET updatedAt = :now WHERE id = :id")
    abstract suspend fun touchOrder(id: Long, now: Long)

    /** Total terbayar bersih (pengembalian sudah mengurangi karena nominalnya negatif). */
    @Query("SELECT COALESCE(SUM(amount), 0) FROM payments WHERE serviceOrderId = :orderId")
    abstract suspend fun getTotalPaid(orderId: Long): Long

    @Query("SELECT * FROM payments WHERE id = :id")
    abstract suspend fun getPayment(id: Long): PaymentEntity?

    @Insert
    abstract suspend fun insertPayment(payment: PaymentEntity): Long

    @Delete
    abstract suspend fun deletePayment(payment: PaymentEntity)

    /**
     * Catat pembayaran. [amount] adalah nominal biasa (positif); untuk [PaymentType.REFUND]
     * disimpan negatif. [note] sudah dirapikan (null bila kosong).
     * @return id pembayaran
     */
    @Transaction
    open suspend fun record(
        orderId: Long,
        type: PaymentType,
        method: PaymentMethod,
        amount: Long,
        paidAt: Long,
        note: String?,
        now: Long
    ): Long {
        PaymentRules.validate(amount, paidAt, now)
        requireNotNull(getOrder(orderId)) { PaymentRules.ORDER_NOT_FOUND_MESSAGE }
        val signed = PaymentRules.signed(type, amount)
        require(getTotalPaid(orderId) + signed >= 0) { PaymentRules.REFUND_TOO_MUCH_MESSAGE }

        val id = insertPayment(
            PaymentEntity(
                serviceOrderId = orderId,
                type = type,
                method = method,
                amount = signed,
                paidAt = paidAt,
                note = note
            )
        )
        touchOrder(orderId, now)
        return id
    }

    /** Hapus satu pembayaran (salah catat), asal uang yang diterima tidak menjadi negatif. */
    @Transaction
    open suspend fun remove(paymentId: Long, now: Long) {
        val payment = requireNotNull(getPayment(paymentId)) { PaymentRules.NOT_FOUND_MESSAGE }
        require(getTotalPaid(payment.serviceOrderId) - payment.amount >= 0) {
            PaymentRules.DELETE_BLOCKED_MESSAGE
        }
        deletePayment(payment)
        touchOrder(payment.serviceOrderId, now)
    }
}
