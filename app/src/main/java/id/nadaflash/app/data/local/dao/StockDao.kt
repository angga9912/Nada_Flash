package id.nadaflash.app.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import id.nadaflash.app.data.local.entity.SparepartEntity
import id.nadaflash.app.data.local.entity.StockMovementEntity
import id.nadaflash.app.domain.model.SparepartInput
import id.nadaflash.app.domain.model.StockMovementType
import id.nadaflash.app.domain.util.SparepartRules

/**
 * Semua perubahan master sparepart dan stok sebagai transaksi. Aturan emasnya: angka stok
 * TIDAK PERNAH berubah tanpa satu baris mutasi di buku stok pada transaksi yang sama.
 *
 * Abstract class agar fungsi bertubuh bisa dibungkus @Transaction dan diuji dengan turunan
 * palsu di memori (lihat [ServiceWorkflowDao] untuk pola yang sama). Masukan sudah
 * dirapikan dan divalidasi oleh StockRepository; kesalahan di sini adalah
 * [IllegalArgumentException] dengan pesan berbahasa Indonesia.
 */
@Dao
abstract class StockDao {

    @Insert
    abstract suspend fun insertSparepart(sparepart: SparepartEntity): Long

    @Update
    abstract suspend fun updateSparepart(sparepart: SparepartEntity)

    @Query("SELECT * FROM spareparts WHERE id = :id")
    abstract suspend fun getSparepart(id: Long): SparepartEntity?

    /** Tambah/kurangi stok di SQL (bertanda). Selalu dipasangkan dengan [insertMovement]. */
    @Query("UPDATE spareparts SET stock = stock + :delta, updatedAt = :now WHERE id = :id")
    abstract suspend fun adjustStock(id: Long, delta: Int, now: Long)

    @Query("UPDATE spareparts SET buyPrice = :buyPrice, updatedAt = :now WHERE id = :id")
    abstract suspend fun setBuyPrice(id: Long, buyPrice: Long, now: Long)

    @Query("UPDATE spareparts SET isActive = 0, updatedAt = :now WHERE id = :id")
    abstract suspend fun archive(id: Long, now: Long)

    @Insert
    abstract suspend fun insertMovement(movement: StockMovementEntity): Long

    /** Jumlah sparepart aktif lain dengan nama + kategori yang sama (tanpa beda huruf besar/kecil). */
    @Query(
        """
        SELECT COUNT(*) FROM spareparts
        WHERE isActive = 1
          AND id != :excludeId
          AND name = :name COLLATE NOCASE
          AND category = :category COLLATE NOCASE
        """
    )
    abstract suspend fun countSame(name: String, category: String, excludeId: Long): Int

    /** Sparepart baru; [initialStock] > 0 dicatat sebagai mutasi "Stok awal". */
    @Transaction
    open suspend fun create(input: SparepartInput, initialStock: Int, now: Long): Long {
        require(initialStock >= 0) { "Stok awal tidak boleh negatif." }
        require(countSame(input.name, input.category, 0L) == 0) { SparepartRules.DUPLICATE_MESSAGE }

        val id = insertSparepart(
            SparepartEntity(
                name = input.name,
                category = input.category,
                compatibility = input.compatibility,
                buyPrice = input.buyPrice,
                sellPrice = input.sellPrice,
                stock = 0,
                minStock = input.minStock,
                createdAt = now,
                updatedAt = now
            )
        )
        if (initialStock > 0) {
            adjustStock(id, initialStock, now)
            insertMovement(
                StockMovementEntity(
                    sparepartId = id,
                    type = StockMovementType.INITIAL,
                    quantityChange = initialStock,
                    unitCost = input.buyPrice.takeIf { it > 0 },
                    createdAt = now
                )
            )
        }
        return id
    }

    /** Ubah data master tanpa menyentuh stok. */
    @Transaction
    open suspend fun updateDetails(id: Long, input: SparepartInput, now: Long) {
        val current = requireNotNull(getSparepart(id)) { SparepartRules.NOT_FOUND_MESSAGE }
        require(countSame(input.name, input.category, id) == 0) { SparepartRules.DUPLICATE_MESSAGE }
        updateSparepart(
            current.copy(
                name = input.name,
                category = input.category,
                compatibility = input.compatibility,
                buyPrice = input.buyPrice,
                sellPrice = input.sellPrice,
                minStock = input.minStock,
                updatedAt = now
            )
        )
    }

    /**
     * Barang masuk. Bila [unitCost] diisi, harga beli sparepart ikut menjadi harga terakhir
     * ini (harga di service lama tidak berubah karena sudah disalin saat dipasang).
     */
    @Transaction
    open suspend fun restock(
        id: Long,
        quantity: Int,
        unitCost: Long?,
        supplier: String?,
        note: String?,
        now: Long
    ) {
        require(quantity > 0) { "Jumlah barang masuk harus lebih dari 0." }
        require(unitCost == null || unitCost >= 0) { "Harga beli tidak boleh negatif." }
        val current = requireNotNull(getSparepart(id)) { SparepartRules.NOT_FOUND_MESSAGE }
        require(current.isActive) { SparepartRules.ARCHIVED_MESSAGE }

        adjustStock(id, quantity, now)
        if (unitCost != null && unitCost > 0 && unitCost != current.buyPrice) {
            setBuyPrice(id, unitCost, now)
        }
        insertMovement(
            StockMovementEntity(
                sparepartId = id,
                type = StockMovementType.RESTOCK,
                quantityChange = quantity,
                unitCost = unitCost?.takeIf { it > 0 },
                supplier = supplier,
                note = note,
                createdAt = now
            )
        )
    }

    /**
     * Koreksi hasil hitung fisik: stok dijadikan [actualStock] dan selisihnya dicatat
     * sebagai mutasi "Penyesuaian".
     * @return selisih (bertanda) yang dicatat
     */
    @Transaction
    open suspend fun correctStock(id: Long, actualStock: Int, note: String?, now: Long): Int {
        require(actualStock >= 0) { "Stok tidak boleh negatif." }
        val current = requireNotNull(getSparepart(id)) { SparepartRules.NOT_FOUND_MESSAGE }
        require(current.isActive) { SparepartRules.ARCHIVED_MESSAGE }
        val delta = actualStock - current.stock
        require(delta != 0) { "Stok sudah sama dengan jumlah tersebut." }

        adjustStock(id, delta, now)
        insertMovement(
            StockMovementEntity(
                sparepartId = id,
                type = StockMovementType.ADJUSTMENT,
                quantityChange = delta,
                note = note,
                createdAt = now
            )
        )
        return delta
    }
}
