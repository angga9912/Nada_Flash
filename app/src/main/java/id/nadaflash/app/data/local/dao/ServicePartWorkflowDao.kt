package id.nadaflash.app.data.local.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import id.nadaflash.app.data.local.entity.ServiceOrderEntity
import id.nadaflash.app.data.local.entity.ServicePartEntity
import id.nadaflash.app.data.local.entity.SparepartEntity
import id.nadaflash.app.data.local.entity.StockMovementEntity
import id.nadaflash.app.domain.model.StockMovementType
import id.nadaflash.app.domain.util.ServicePartRules
import id.nadaflash.app.domain.util.SparepartRules

/**
 * Memasang, mengubah, dan melepas sparepart pada service sebagai transaksi. Untuk sparepart
 * dari stok, baris service, angka stok, dan mutasi stok SELALU berubah bersamaan: stok tidak
 * pernah bergerak tanpa satu baris mutasi, dan tidak pernah turun di bawah nol.
 * Sparepart "beli luar" (tanpa sparepartId) tidak menyentuh stok.
 *
 * Abstract class agar fungsi bertubuh bisa dibungkus @Transaction dan diuji dengan turunan
 * palsu di memori (pola yang sama dengan [StockDao]). Aturannya ada di [ServicePartRules];
 * kesalahan di sini adalah [IllegalArgumentException] berpesan Indonesia.
 */
@Dao
abstract class ServicePartWorkflowDao {

    @Query("SELECT * FROM service_orders WHERE id = :id")
    abstract suspend fun getOrder(id: Long): ServiceOrderEntity?

    @Query("UPDATE service_orders SET updatedAt = :now WHERE id = :id")
    abstract suspend fun touchOrder(id: Long, now: Long)

    @Query("SELECT * FROM spareparts WHERE id = :id")
    abstract suspend fun getSparepart(id: Long): SparepartEntity?

    /** Tambah/kurangi stok di SQL (bertanda). Selalu dipasangkan dengan [insertMovement]. */
    @Query("UPDATE spareparts SET stock = stock + :delta, updatedAt = :now WHERE id = :id")
    abstract suspend fun adjustStock(id: Long, delta: Int, now: Long)

    @Insert
    abstract suspend fun insertMovement(movement: StockMovementEntity): Long

    @Query("SELECT * FROM service_parts WHERE id = :id")
    abstract suspend fun getPart(id: Long): ServicePartEntity?

    @Insert
    abstract suspend fun insertPart(part: ServicePartEntity): Long

    @Update
    abstract suspend fun updatePart(part: ServicePartEntity)

    @Delete
    abstract suspend fun deletePart(part: ServicePartEntity)

    /**
     * Pasang sparepart dari stok. [sellPrice] null = pakai harga jual master. Harga beli dan
     * nama disalin (snapshot) agar laporan laba tetap benar walau master berubah.
     * @return id baris sparepart pada service
     */
    @Transaction
    open suspend fun addFromStock(
        orderId: Long,
        sparepartId: Long,
        quantity: Int,
        sellPrice: Long?,
        now: Long
    ): Long {
        ServicePartRules.requireQuantity(quantity)
        val order = requireNotNull(getOrder(orderId)) { ServicePartRules.ORDER_NOT_FOUND_MESSAGE }
        ServicePartRules.requireCanAdd(order.status)
        val sparepart = requireNotNull(getSparepart(sparepartId)) { SparepartRules.NOT_FOUND_MESSAGE }
        require(sparepart.isActive) { SparepartRules.ARCHIVED_MESSAGE }
        require(sparepart.stock >= quantity) {
            ServicePartRules.stockShortMessage(sparepart.name, sparepart.stock)
        }
        val price = sellPrice ?: sparepart.sellPrice
        ServicePartRules.requirePrices(sparepart.buyPrice, price)

        val partId = insertPart(
            ServicePartEntity(
                serviceOrderId = orderId,
                sparepartId = sparepartId,
                name = sparepart.name,
                quantity = quantity,
                buyPrice = sparepart.buyPrice,
                sellPrice = price,
                createdAt = now
            )
        )
        adjustStock(sparepartId, -quantity, now)
        insertMovement(
            StockMovementEntity(
                sparepartId = sparepartId,
                type = StockMovementType.USED_IN_SERVICE,
                quantityChange = -quantity,
                unitCost = sparepart.buyPrice.takeIf { it > 0 },
                serviceOrderId = orderId,
                note = "Service ${order.serviceNumber}",
                createdAt = now
            )
        )
        touchOrder(orderId, now)
        return partId
    }

    /** Catat sparepart "beli luar": ikut tagihan dan laba, tetapi tidak menyentuh stok. */
    @Transaction
    open suspend fun addExternal(
        orderId: Long,
        name: String,
        quantity: Int,
        buyPrice: Long,
        sellPrice: Long,
        now: Long
    ): Long {
        val cleanName = ServicePartRules.cleanName(name)
        ServicePartRules.requireQuantity(quantity)
        ServicePartRules.requirePrices(buyPrice, sellPrice)
        val order = requireNotNull(getOrder(orderId)) { ServicePartRules.ORDER_NOT_FOUND_MESSAGE }
        ServicePartRules.requireCanAdd(order.status)

        val partId = insertPart(
            ServicePartEntity(
                serviceOrderId = orderId,
                sparepartId = null,
                name = cleanName,
                quantity = quantity,
                buyPrice = buyPrice,
                sellPrice = sellPrice,
                createdAt = now
            )
        )
        touchOrder(orderId, now)
        return partId
    }

    /**
     * Ubah jumlah dan harga jual satu baris. Untuk sparepart dari stok, selisih jumlah
     * dipotong atau dikembalikan ke stok (dengan mutasi), dan tidak boleh melebihi stok tersisa.
     * Tanpa perubahan apa pun, tidak ada yang ditulis.
     */
    @Transaction
    open suspend fun updateLine(partId: Long, quantity: Int, sellPrice: Long, now: Long) {
        ServicePartRules.requireQuantity(quantity)
        val part = requireNotNull(getPart(partId)) { ServicePartRules.NOT_FOUND_MESSAGE }
        val order = requireNotNull(getOrder(part.serviceOrderId)) { ServicePartRules.ORDER_NOT_FOUND_MESSAGE }
        ServicePartRules.requireCanAdd(order.status)
        ServicePartRules.requirePrices(part.buyPrice, sellPrice)
        if (quantity == part.quantity && sellPrice == part.sellPrice) return

        val sparepartId = part.sparepartId
        val delta = quantity - part.quantity // > 0: pakai lebih banyak
        if (sparepartId != null && delta != 0) {
            val sparepart = requireNotNull(getSparepart(sparepartId)) { SparepartRules.NOT_FOUND_MESSAGE }
            if (delta > 0) {
                require(sparepart.stock >= delta) {
                    ServicePartRules.stockShortMessage(sparepart.name, sparepart.stock)
                }
            }
            adjustStock(sparepartId, -delta, now)
            insertMovement(
                StockMovementEntity(
                    sparepartId = sparepartId,
                    type = if (delta > 0) {
                        StockMovementType.USED_IN_SERVICE
                    } else {
                        StockMovementType.RETURNED_FROM_SERVICE
                    },
                    quantityChange = -delta,
                    unitCost = part.buyPrice.takeIf { it > 0 },
                    serviceOrderId = order.id,
                    note = "Jumlah diubah di service ${order.serviceNumber}",
                    createdAt = now
                )
            )
        }
        updatePart(part.copy(quantity = quantity, sellPrice = sellPrice))
        touchOrder(order.id, now)
    }

    /** Lepas satu baris; sparepart dari stok dikembalikan ke stok (dengan mutasi). */
    @Transaction
    open suspend fun removeLine(partId: Long, now: Long) {
        val part = requireNotNull(getPart(partId)) { ServicePartRules.NOT_FOUND_MESSAGE }
        val order = requireNotNull(getOrder(part.serviceOrderId)) { ServicePartRules.ORDER_NOT_FOUND_MESSAGE }
        ServicePartRules.requireCanRemove(order.status)

        deletePart(part)
        val sparepartId = part.sparepartId
        if (sparepartId != null) {
            adjustStock(sparepartId, part.quantity, now)
            insertMovement(
                StockMovementEntity(
                    sparepartId = sparepartId,
                    type = StockMovementType.RETURNED_FROM_SERVICE,
                    quantityChange = part.quantity,
                    unitCost = part.buyPrice.takeIf { it > 0 },
                    serviceOrderId = order.id,
                    note = "Dilepas dari service ${order.serviceNumber}",
                    createdAt = now
                )
            )
        }
        touchOrder(order.id, now)
    }
}
