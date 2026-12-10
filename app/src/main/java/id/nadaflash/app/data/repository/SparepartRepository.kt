package id.nadaflash.app.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import id.nadaflash.app.data.local.dao.SparepartDao
import id.nadaflash.app.data.local.dao.StockMovementDao
import id.nadaflash.app.data.local.entity.SparepartEntity
import id.nadaflash.app.data.local.entity.StockMovementEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Bacaan data sparepart dan buku mutasi stok. Perubahannya ada di [StockRepository].
 */
@Singleton
class SparepartRepository @Inject constructor(
    private val sparepartDao: SparepartDao,
    private val stockMovementDao: StockMovementDao
) {
    /**
     * Daftar stok berhalaman. [query] cocok sebagian pada nama, kategori, atau tipe HP yang
     * kompatibel; kosong = semua. [lowStockOnly] = hanya yang menipis atau habis.
     */
    fun pagingList(query: String, lowStockOnly: Boolean): Flow<PagingData<SparepartEntity>> =
        Pager(PagingConfig(pageSize = PAGE_SIZE, enablePlaceholders = false)) {
            sparepartDao.pagingList(query.trim(), lowStockOnly)
        }.flow

    /** Pilihan sparepart aktif saat memasang ke service; [query] kosong = semua (dibatasi [limit]). */
    suspend fun searchForPicker(query: String, limit: Int = PICKER_LIMIT): List<SparepartEntity> =
        sparepartDao.searchForPicker(query.trim(), limit)

    fun observe(id: Long): Flow<SparepartEntity?> = sparepartDao.observeById(id)

    suspend fun getById(id: Long): SparepartEntity? = sparepartDao.getById(id)

    /** Riwayat mutasi satu sparepart, terbaru di atas. */
    fun observeMovements(sparepartId: Long, limit: Int = MOVEMENT_LIMIT): Flow<List<StockMovementEntity>> =
        stockMovementDao.observeBySparepart(sparepartId, limit)

    /** Kategori yang sudah pernah dipakai, untuk saran di form. */
    fun observeCategories(): Flow<List<String>> = sparepartDao.observeCategories()

    /** Jumlah sparepart menipis/habis (lencana di tab Stok dan beranda). */
    fun observeLowStockCount(): Flow<Int> = sparepartDao.observeLowStockCount()

    companion object {
        const val PAGE_SIZE = 30
        const val MOVEMENT_LIMIT = 50
        const val PICKER_LIMIT = 20
    }
}
