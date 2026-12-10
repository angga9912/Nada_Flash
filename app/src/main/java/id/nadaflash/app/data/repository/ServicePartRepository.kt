package id.nadaflash.app.data.repository

import id.nadaflash.app.data.local.dao.ServicePartWorkflowDao
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Sparepart yang terpasang pada service. Setiap perubahan untuk sparepart dari stok juga
 * menggerakkan stok (dengan mutasi) dalam transaksi yang sama; "beli luar" tidak menyentuh stok.
 *
 * Masukan yang tidak valid ditolak dengan [IllegalArgumentException] berpesan Indonesia
 * (aman ditampilkan; ViewModel yang menangkapnya). Aturannya ada di
 * [id.nadaflash.app.domain.util.ServicePartRules].
 */
@Singleton
class ServicePartRepository @Inject constructor(
    private val dao: ServicePartWorkflowDao
) {
    /** Pasang dari stok. [sellPrice] null = harga jual master. Mengembalikan id baris. */
    suspend fun addFromStock(
        orderId: Long,
        sparepartId: Long,
        quantity: Int,
        sellPrice: Long? = null,
        now: Long = System.currentTimeMillis()
    ): Long = dao.addFromStock(orderId, sparepartId, quantity, sellPrice, now)

    /** Catat sparepart beli luar (tanpa potong stok). Mengembalikan id baris. */
    suspend fun addExternal(
        orderId: Long,
        name: String,
        quantity: Int,
        buyPrice: Long,
        sellPrice: Long,
        now: Long = System.currentTimeMillis()
    ): Long = dao.addExternal(orderId, name, quantity, buyPrice, sellPrice, now)

    /** Ubah jumlah dan harga jual satu baris. */
    suspend fun update(
        partId: Long,
        quantity: Int,
        sellPrice: Long,
        now: Long = System.currentTimeMillis()
    ) = dao.updateLine(partId, quantity, sellPrice, now)

    /** Lepas satu baris; yang dari stok dikembalikan ke stok. */
    suspend fun remove(partId: Long, now: Long = System.currentTimeMillis()) =
        dao.removeLine(partId, now)
}
