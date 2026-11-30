package id.nadaflash.app.data.local.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import id.nadaflash.app.data.local.entity.ServicePartEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO ini TIDAK mengubah stok. Pemasangan/pelepasan sparepart harus dilakukan lewat
 * repository dalam satu transaksi: ubah baris di sini + SparepartDao.adjustStock()
 * + StockMovementDao.insert().
 */
@Dao
interface ServicePartDao {

    @Insert
    suspend fun insert(part: ServicePartEntity): Long

    @Update
    suspend fun update(part: ServicePartEntity)

    @Delete
    suspend fun delete(part: ServicePartEntity)

    @Query("SELECT * FROM service_parts WHERE id = :id")
    suspend fun getById(id: Long): ServicePartEntity?

    @Query("SELECT * FROM service_parts WHERE serviceOrderId = :orderId ORDER BY createdAt")
    fun observeByOrder(orderId: Long): Flow<List<ServicePartEntity>>

    /** Dipakai saat service dihapus/dibatalkan untuk mengembalikan stok. */
    @Query("SELECT * FROM service_parts WHERE serviceOrderId = :orderId")
    suspend fun getByOrder(orderId: Long): List<ServicePartEntity>
}
