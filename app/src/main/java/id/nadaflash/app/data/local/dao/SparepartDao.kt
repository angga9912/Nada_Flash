package id.nadaflash.app.data.local.dao

import androidx.paging.PagingSource
import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import id.nadaflash.app.data.local.entity.SparepartEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SparepartDao {

    @Insert
    suspend fun insert(sparepart: SparepartEntity): Long

    @Update
    suspend fun update(sparepart: SparepartEntity)

    @Query("SELECT * FROM spareparts WHERE id = :id")
    suspend fun getById(id: Long): SparepartEntity?

    @Query("SELECT * FROM spareparts WHERE id = :id")
    fun observeById(id: Long): Flow<SparepartEntity?>

    /**
     * Tambah/kurangi stok secara atomik di SQL (aman dari "baca-lalu-tulis" yang tumpang tindih).
     * [delta] bertanda. WAJIB dipanggil bersama StockMovementDao.insert() dalam satu transaksi.
     */
    @Query("UPDATE spareparts SET stock = stock + :delta, updatedAt = :now WHERE id = :id")
    suspend fun adjustStock(id: Long, delta: Int, now: Long)

    /** Arsipkan (sembunyikan dari daftar & pencarian) tanpa menghapus riwayat. */
    @Query("UPDATE spareparts SET isActive = 0, updatedAt = :now WHERE id = :id")
    suspend fun archive(id: Long, now: Long)

    /**
     * Daftar stok (Paging). Cari: nama / kategori / kompatibilitas tipe HP.
     * [lowStockOnly] = true menampilkan hanya yang stoknya menipis.
     */
    @Query(
        """
        SELECT * FROM spareparts
        WHERE isActive = 1
          AND (:query = ''
               OR name LIKE '%' || :query || '%'
               OR category LIKE '%' || :query || '%'
               OR compatibility LIKE '%' || :query || '%')
          AND (:lowStockOnly = 0 OR stock <= minStock)
        ORDER BY name COLLATE NOCASE
        """
    )
    fun pagingList(query: String, lowStockOnly: Boolean): PagingSource<Int, SparepartEntity>

    /** Saran sparepart di form service (mis. ketik "lcd a12" -> LCD yang kompatibel). */
    @Query(
        """
        SELECT * FROM spareparts
        WHERE isActive = 1
          AND (name LIKE '%' || :query || '%'
               OR category LIKE '%' || :query || '%'
               OR compatibility LIKE '%' || :query || '%')
        ORDER BY name COLLATE NOCASE
        LIMIT :limit
        """
    )
    suspend fun searchForPicker(query: String, limit: Int): List<SparepartEntity>

    /** Peringatan stok menipis (badge & dashboard). */
    @Query("SELECT * FROM spareparts WHERE isActive = 1 AND stock <= minStock ORDER BY stock, name COLLATE NOCASE")
    fun observeLowStock(): Flow<List<SparepartEntity>>

    @Query("SELECT COUNT(*) FROM spareparts WHERE isActive = 1 AND stock <= minStock")
    fun observeLowStockCount(): Flow<Int>

    /** Saran kategori di form sparepart. */
    @Query("SELECT DISTINCT category FROM spareparts WHERE category != '' ORDER BY category COLLATE NOCASE")
    fun observeCategories(): Flow<List<String>>
}
