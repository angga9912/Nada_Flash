package id.nadaflash.app.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import id.nadaflash.app.data.local.entity.ServiceLogEntity
import kotlinx.coroutines.flow.Flow

/** Log bersifat append-only: tidak ada update/delete manual (terhapus lewat CASCADE). */
@Dao
interface ServiceLogDao {

    @Insert
    suspend fun insert(log: ServiceLogEntity): Long

    /** Garis waktu service, entri terbaru di atas. */
    @Query("SELECT * FROM service_logs WHERE serviceOrderId = :orderId ORDER BY createdAt DESC, id DESC")
    fun observeByOrder(orderId: Long): Flow<List<ServiceLogEntity>>
}
