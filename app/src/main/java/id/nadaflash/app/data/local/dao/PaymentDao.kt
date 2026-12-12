package id.nadaflash.app.data.local.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import id.nadaflash.app.data.local.entity.PaymentEntity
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

    /** Total terbayar bersih (refund sudah mengurangi karena nominalnya negatif). */
    @Query("SELECT COALESCE(SUM(amount), 0) FROM payments WHERE serviceOrderId = :orderId")
    suspend fun getTotalPaid(orderId: Long): Long
}
