package id.nadaflash.app.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import id.nadaflash.app.data.local.entity.StockMovementEntity
import kotlinx.coroutines.flow.Flow

/** Buku mutasi stok bersifat append-only. */
@Dao
interface StockMovementDao {

    @Insert
    suspend fun insert(movement: StockMovementEntity): Long

    /** Riwayat mutasi satu sparepart, terbaru di atas. */
    @Query(
        """
        SELECT * FROM stock_movements
        WHERE sparepartId = :sparepartId
        ORDER BY createdAt DESC, id DESC
        LIMIT :limit
        """
    )
    fun observeBySparepart(sparepartId: Long, limit: Int): Flow<List<StockMovementEntity>>
}
