package id.nadaflash.app.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import id.nadaflash.app.data.local.entity.ServiceLogEntity
import id.nadaflash.app.data.local.entity.ServiceOrderEntity
import id.nadaflash.app.domain.model.BillingInput
import id.nadaflash.app.domain.model.ServiceLogType
import id.nadaflash.app.domain.model.ServiceStatus
import id.nadaflash.app.domain.util.ServiceWorkflow

/**
 * Perubahan status, catatan, dan biaya sebagai transaksi: service dan riwayatnya selalu
 * berubah bersama, tidak pernah setengah-setengah.
 *
 * Seperti [ServiceIntakeDao], dibuat abstract class agar logika bertubuh bisa diuji dengan
 * turunan palsu di memori. Aturan perhitungannya ada di [ServiceWorkflow].
 */
@Dao
abstract class ServiceWorkflowDao {

    @Query("SELECT * FROM service_orders WHERE id = :id")
    abstract suspend fun getOrder(id: Long): ServiceOrderEntity?

    @Update
    abstract suspend fun updateOrder(order: ServiceOrderEntity)

    @Insert
    abstract suspend fun insertLog(log: ServiceLogEntity): Long

    /**
     * Ganti status + catat riwayat. [note] sudah dirapikan (null bila kosong).
     * @throws IllegalArgumentException bila service tidak ada, status sama, atau biaya tidak valid
     */
    @Transaction
    open suspend fun changeStatus(
        orderId: Long,
        newStatus: ServiceStatus,
        note: String?,
        billing: BillingInput?,
        now: Long
    ): ServiceOrderEntity {
        val order = requireNotNull(getOrder(orderId)) { "Service tidak ditemukan." }
        val updated = ServiceWorkflow.applyStatus(order, newStatus, billing, now)
        updateOrder(updated)
        insertLog(
            ServiceLogEntity(
                serviceOrderId = orderId,
                type = ServiceLogType.STATUS_CHANGE,
                status = newStatus,
                note = note,
                createdAt = now
            )
        )
        return updated
    }

    /** Catatan pengerjaan tanpa mengubah status; dicatat bersama status yang sedang berjalan. */
    @Transaction
    open suspend fun addNote(orderId: Long, note: String, now: Long): ServiceLogEntity {
        require(note.isNotBlank()) { "Catatan tidak boleh kosong." }
        val order = requireNotNull(getOrder(orderId)) { "Service tidak ditemukan." }
        val log = ServiceLogEntity(
            serviceOrderId = orderId,
            type = ServiceLogType.NOTE,
            status = order.status,
            note = note,
            createdAt = now
        )
        val id = insertLog(log)
        updateOrder(order.copy(updatedAt = now))
        return log.copy(id = id)
    }

    /** Ubah biaya jasa, diskon, dan garansi tanpa mengubah status. */
    @Transaction
    open suspend fun updateBilling(orderId: Long, billing: BillingInput, now: Long): ServiceOrderEntity {
        val order = requireNotNull(getOrder(orderId)) { "Service tidak ditemukan." }
        val updated = ServiceWorkflow.applyBilling(order, billing, now)
        updateOrder(updated)
        return updated
    }
}
