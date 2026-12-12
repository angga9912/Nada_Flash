package id.nadaflash.app.data.local.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import id.nadaflash.app.data.local.entity.PaymentEntity
import id.nadaflash.app.data.local.relation.MethodTotal
import id.nadaflash.app.data.local.relation.PaymentExportRow
import id.nadaflash.app.data.local.relation.PaymentTime
import id.nadaflash.app.data.local.relation.PaymentTotals
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentDao {

    @Insert
    suspend fun insert(payment: PaymentEntity): Long

    @Update
    suspend fun update(payment: PaymentEntity)

    @Delete
    suspend fun delete(payment: PaymentEntity)

    @Query("SELECT * FROM payments WHERE serviceOrderId = :orderId ORDER BY paidAt, id")
    fun observeByOrder(orderId: Long): Flow<List<PaymentEntity>>

    /**
     * Uang masuk BERSIH mulai [fromMillis] sampai sebelum [toMillis], menurut tanggal bayar (dasar kas;
     * pengembalian bernominal negatif sudah mengurangi). Dipakai Beranda dan Laporan.
     */
    @Query("SELECT COALESCE(SUM(amount), 0) FROM payments WHERE paidAt >= :fromMillis AND paidAt < :toMillis")
    fun observeNetBetween(fromMillis: Long, toMillis: Long): Flow<Long>

    // ---------- Laporan ----------

    /** Uang masuk, uang kembali, dan jumlah transaksi pada periode (menurut tanggal bayar). */
    @Query(
        """
        SELECT COALESCE(SUM(CASE WHEN amount > 0 THEN amount ELSE 0 END), 0) AS received,
               COALESCE(SUM(CASE WHEN amount < 0 THEN -amount ELSE 0 END), 0) AS refunded,
               COUNT(*) AS paymentCount
        FROM payments
        WHERE paidAt >= :fromMillis AND paidAt < :toMillis
        """
    )
    fun observePaymentTotals(fromMillis: Long, toMillis: Long): Flow<PaymentTotals>

    /** Total bersih per metode bayar; metode tanpa transaksi tidak muncul. */
    @Query(
        """
        SELECT method AS method, COALESCE(SUM(amount), 0) AS total
        FROM payments
        WHERE paidAt >= :fromMillis AND paidAt < :toMillis
        GROUP BY method
        """
    )
    fun observeMethodTotals(fromMillis: Long, toMillis: Long): Flow<List<MethodTotal>>

    /** Waktu dan nominal tiap pembayaran, untuk grafik per hari/bulan. */
    @Query("SELECT paidAt AS paidAt, amount AS amount FROM payments WHERE paidAt >= :fromMillis AND paidAt < :toMillis")
    fun observePaymentTimes(fromMillis: Long, toMillis: Long): Flow<List<PaymentTime>>

    /** Rincian pembayaran periode untuk ekspor, urut waktu. */
    @Query(
        """
        SELECT p.paidAt AS paidAt,
               so.serviceNumber AS serviceNumber,
               c.name AS customerName,
               p.type AS type,
               p.method AS method,
               p.amount AS amount,
               p.note AS note
        FROM payments p
        INNER JOIN service_orders so ON so.id = p.serviceOrderId
        INNER JOIN customers c ON c.id = so.customerId
        WHERE p.paidAt >= :fromMillis AND p.paidAt < :toMillis
        ORDER BY p.paidAt, p.id
        """
    )
    suspend fun getExportRows(fromMillis: Long, toMillis: Long): List<PaymentExportRow>

    /** Total terbayar bersih (refund sudah mengurangi karena nominalnya negatif). */
    @Query("SELECT COALESCE(SUM(amount), 0) FROM payments WHERE serviceOrderId = :orderId")
    suspend fun getTotalPaid(orderId: Long): Long
}
