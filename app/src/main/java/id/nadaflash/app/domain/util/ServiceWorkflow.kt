package id.nadaflash.app.domain.util

import id.nadaflash.app.data.local.entity.ServiceOrderEntity
import id.nadaflash.app.domain.model.BillingInput
import id.nadaflash.app.domain.model.ServiceStatus

/**
 * Aturan perubahan status dan biaya, ditulis sebagai fungsi murni (tanpa database) supaya
 * mudah diuji. [id.nadaflash.app.data.local.dao.ServiceWorkflowDao] memanggilnya di dalam transaksi.
 *
 * Aturan:
 * - Perpindahan status bebas (boleh lompat atau dibuka kembali), tetapi harus ke status yang berbeda.
 * - completedAt diisi SEKALI, saat pertama kali service mencapai Selesai (atau langsung Diambil).
 * - pickedUpAt dan warrantyEndsAt hanya berlaku selama status = Diambil; keluar dari status itu
 *   keduanya dikosongkan, dan garansi dihitung ulang bila service diambil lagi.
 * - Garansi = waktu diambil + warrantyDays hari. 0 hari = tanpa garansi (warrantyEndsAt = null).
 */
object ServiceWorkflow {

    const val DAY_MILLIS: Long = 24L * 60 * 60 * 1000
    const val MAX_WARRANTY_DAYS = 3650

    fun validate(billing: BillingInput) {
        require(billing.laborCost >= 0) { "Biaya jasa tidak boleh negatif." }
        require(billing.discount >= 0) { "Diskon tidak boleh negatif." }
        require(billing.warrantyDays in 0..MAX_WARRANTY_DAYS) {
            "Garansi harus 0 sampai $MAX_WARRANTY_DAYS hari."
        }
    }

    /** Menerapkan biaya + garansi baru tanpa mengubah status. */
    fun applyBilling(order: ServiceOrderEntity, billing: BillingInput, now: Long): ServiceOrderEntity {
        validate(billing)
        val pickedUpAt = order.pickedUpAt
        val warrantyEndsAt =
            if (order.status == ServiceStatus.PICKED_UP && pickedUpAt != null && billing.warrantyDays > 0) {
                pickedUpAt + billing.warrantyDays * DAY_MILLIS
            } else {
                null
            }
        return order.copy(
            laborCost = billing.laborCost,
            discount = billing.discount,
            warrantyDays = billing.warrantyDays,
            warrantyEndsAt = warrantyEndsAt,
            updatedAt = now
        )
    }

    /** Memindahkan service ke [newStatus]; [billing] (opsional) diterapkan lebih dulu. */
    fun applyStatus(
        order: ServiceOrderEntity,
        newStatus: ServiceStatus,
        billing: BillingInput?,
        now: Long
    ): ServiceOrderEntity {
        require(newStatus != order.status) { "Service sudah berstatus ${newStatus.label}." }
        val billed = if (billing != null) applyBilling(order, billing, now) else order

        val completedAt = billed.completedAt
            ?: if (newStatus == ServiceStatus.DONE || newStatus == ServiceStatus.PICKED_UP) now else null
        val pickedUp = newStatus == ServiceStatus.PICKED_UP
        return billed.copy(
            status = newStatus,
            completedAt = completedAt,
            pickedUpAt = if (pickedUp) now else null,
            warrantyEndsAt = if (pickedUp && billed.warrantyDays > 0) {
                now + billed.warrantyDays * DAY_MILLIS
            } else {
                null
            },
            updatedAt = now
        )
    }
}
