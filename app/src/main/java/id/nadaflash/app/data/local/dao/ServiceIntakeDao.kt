package id.nadaflash.app.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import id.nadaflash.app.data.local.entity.NumberSequenceEntity
import id.nadaflash.app.data.local.entity.PaymentEntity
import id.nadaflash.app.data.local.entity.ServiceLogEntity
import id.nadaflash.app.data.local.entity.ServiceOrderEntity
import id.nadaflash.app.domain.model.ReceivedService
import id.nadaflash.app.domain.model.ServiceLogType
import id.nadaflash.app.domain.model.ServiceStatus
import id.nadaflash.app.domain.util.ServiceNumber

/**
 * Penerimaan service sebagai SATU transaksi: ambil nomor urut, simpan service, catat riwayat
 * "Diterima", dan (bila ada) catat DP. Bila salah satu langkah gagal, semuanya dibatalkan,
 * sehingga tidak ada nomor bolong, service tanpa riwayat, atau DP tanpa service.
 *
 * Dibuat sebagai abstract class agar [receive] bisa berupa fungsi bertubuh yang dibungkus
 * @Transaction. Karena logikanya hanya memakai fungsi abstrak di bawah, unit test cukup
 * membuat turunan palsu di memori.
 */
@Dao
abstract class ServiceIntakeDao {

    @Query("SELECT lastValue FROM number_sequences WHERE prefix = :prefix")
    abstract suspend fun getLastValue(prefix: String): Int?

    @Upsert
    abstract suspend fun upsertSequence(sequence: NumberSequenceEntity)

    @Insert
    abstract suspend fun insertOrder(order: ServiceOrderEntity): Long

    @Insert
    abstract suspend fun insertLog(log: ServiceLogEntity): Long

    @Insert
    abstract suspend fun insertPayment(payment: PaymentEntity): Long

    /**
     * @param order service baru; serviceNumber dan id diisi di sini
     * @param prefix kunci harian, mis. "SRV-20261201"
     * @param downPayment DP awal (serviceOrderId diisi di sini), atau null bila tanpa DP
     */
    @Transaction
    open suspend fun receive(
        order: ServiceOrderEntity,
        prefix: String,
        initialNote: String?,
        downPayment: PaymentEntity?
    ): ReceivedService {
        val sequence = (getLastValue(prefix) ?: 0) + 1
        upsertSequence(NumberSequenceEntity(prefix = prefix, lastValue = sequence))

        val serviceNumber = ServiceNumber.format(prefix, sequence)
        val orderId = insertOrder(order.copy(serviceNumber = serviceNumber))

        insertLog(
            ServiceLogEntity(
                serviceOrderId = orderId,
                type = ServiceLogType.STATUS_CHANGE,
                status = ServiceStatus.RECEIVED,
                note = initialNote,
                createdAt = order.createdAt
            )
        )
        if (downPayment != null) {
            insertPayment(downPayment.copy(serviceOrderId = orderId))
        }
        return ReceivedService(id = orderId, serviceNumber = serviceNumber)
    }
}
