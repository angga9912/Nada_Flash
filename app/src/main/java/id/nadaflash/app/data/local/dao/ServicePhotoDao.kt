package id.nadaflash.app.data.local.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import id.nadaflash.app.data.local.entity.ServicePhotoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ServicePhotoDao {

    @Insert
    suspend fun insert(photo: ServicePhotoEntity): Long

    /** Hapus barisnya saja; repository bertugas menghapus file gambarnya di storage. */
    @Delete
    suspend fun delete(photo: ServicePhotoEntity)

    @Query("SELECT * FROM service_photos WHERE serviceOrderId = :orderId ORDER BY createdAt")
    fun observeByOrder(orderId: Long): Flow<List<ServicePhotoEntity>>

    /** Dipakai sebelum menghapus service, untuk mengumpulkan file yang harus dibersihkan. */
    @Query("SELECT * FROM service_photos WHERE serviceOrderId = :orderId")
    suspend fun getByOrder(orderId: Long): List<ServicePhotoEntity>
}
