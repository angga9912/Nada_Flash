package id.nadaflash.app.data.repository

import id.nadaflash.app.data.local.dao.StockDao
import id.nadaflash.app.domain.model.SparepartInput
import id.nadaflash.app.domain.util.SparepartRules
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Perubahan master sparepart dan stok. Bacaannya ada di [SparepartRepository].
 *
 * Masukan dirapikan dan divalidasi di sini; yang tidak valid ditolak dengan
 * [IllegalArgumentException] berpesan Indonesia (aman ditampilkan, ViewModel yang menangkapnya).
 * Setiap perubahan angka stok otomatis tercatat sebagai satu mutasi di buku stok.
 */
@Singleton
class StockRepository @Inject constructor(
    private val stockDao: StockDao
) {
    /** Sparepart baru. [initialStock] > 0 dicatat sebagai mutasi "Stok awal". Mengembalikan id. */
    suspend fun create(
        input: SparepartInput,
        initialStock: Int = 0,
        now: Long = System.currentTimeMillis()
    ): Long {
        val clean = validated(input)
        return stockDao.create(clean, initialStock, now)
    }

    /** Ubah data master (stok tidak ikut berubah). */
    suspend fun updateDetails(
        id: Long,
        input: SparepartInput,
        now: Long = System.currentTimeMillis()
    ) {
        stockDao.updateDetails(id, validated(input), now)
    }

    /** Barang masuk; [unitCost] (bila diisi dan > 0) menjadi harga beli terakhir. */
    suspend fun restock(
        id: Long,
        quantity: Int,
        unitCost: Long? = null,
        supplier: String? = null,
        note: String? = null,
        now: Long = System.currentTimeMillis()
    ) {
        stockDao.restock(id, quantity, unitCost, supplier.cleaned(), note.cleaned(), now)
    }

    /** Koreksi hasil hitung fisik. Mengembalikan selisih bertanda yang dicatat. */
    suspend fun correctStock(
        id: Long,
        actualStock: Int,
        note: String? = null,
        now: Long = System.currentTimeMillis()
    ): Int = stockDao.correctStock(id, actualStock, note.cleaned(), now)

    /** Sembunyikan dari daftar dan pencarian; riwayat mutasi dan service lama tetap utuh. */
    suspend fun archive(id: Long, now: Long = System.currentTimeMillis()) {
        requireNotNull(stockDao.getSparepart(id)) { SparepartRules.NOT_FOUND_MESSAGE }
        stockDao.archive(id, now)
    }

    private fun validated(input: SparepartInput): SparepartInput {
        val clean = SparepartRules.normalize(input)
        SparepartRules.validate(clean)?.let { throw IllegalArgumentException(it) }
        return clean
    }

    private fun String?.cleaned(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
}
