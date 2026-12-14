package id.nadaflash.app.ui.service

import android.net.Uri
import id.nadaflash.app.data.local.entity.PaymentEntity
import id.nadaflash.app.data.local.entity.ServiceLogEntity
import id.nadaflash.app.data.local.entity.ServiceOrderEntity
import id.nadaflash.app.data.local.entity.ServicePartEntity
import id.nadaflash.app.data.local.entity.ServicePhotoEntity
import id.nadaflash.app.data.local.relation.ServiceOrderDetail
import id.nadaflash.app.domain.model.BillingInput
import id.nadaflash.app.domain.model.ServiceStatus
import id.nadaflash.app.domain.util.ServiceWorkflow
import id.nadaflash.app.ui.common.formatDate
import id.nadaflash.app.ui.common.formatRupiah

/** Tampilan kunci layar: tersembunyi secara bawaan, dibuka hanya atas permintaan pemilik. */
sealed interface ScreenLockView {
    data object Hidden : ScreenLockView
    data class Shown(val text: String) : ScreenLockView

    /** Data terenkripsi tidak bisa dibuka (mis. dipulihkan dari HP lain). */
    data object Unreadable : ScreenLockView
}

/** Draf pesan WhatsApp yang sedang disunting di dialog. */
data class WhatsAppDraft(val templateStatus: ServiceStatus, val message: String)

data class ServiceDetailUiState(
    val isLoading: Boolean = true,
    /** Null setelah selesai memuat berarti service tidak ditemukan. */
    val detail: ServiceOrderDetail? = null,
    /** Riwayat, terbaru di atas. */
    val logs: List<ServiceLogEntity> = emptyList(),
    /** Foto, yang pertama diambil di depan. */
    val photos: List<ServicePhotoEntity> = emptyList(),
    /** Sparepart terpasang, urut waktu pasang. */
    val parts: List<ServicePartEntity> = emptyList(),
    /** Pembayaran, urut waktu bayar. */
    val payments: List<PaymentEntity> = emptyList(),
    val defaultWarrantyDays: Int = 0,
    val isBusy: Boolean = false,
    val screenLock: ScreenLockView = ScreenLockView.Hidden,
    val whatsApp: WhatsAppDraft? = null
)

sealed interface ServiceDetailEvent {
    data class Message(val text: String) : ServiceDetailEvent
    data class StatusChanged(val status: ServiceStatus) : ServiceDetailEvent

    /** Nota sudah jadi: [share] true = buka pilihan Bagikan, false = buka di aplikasi pembaca. */
    data class OpenFile(
        val uri: Uri,
        val mimeType: String,
        val fileName: String,
        val share: Boolean
    ) : ServiceDetailEvent

    /** Printer thermal belum dipilih; layar menawarkan jalan pintas ke Pengaturan Printer. */
    data object PrinterNotSet : ServiceDetailEvent
}

/**
 * Isian biaya final dan garansi (teks angka, seperti di form lain). [toInput] menghasilkan
 * null bila isiannya belum bisa diterima.
 */
data class BillingForm(
    val laborCost: String = "",
    val discount: String = "",
    val warrantyDays: String = ""
) {
    fun toInput(): BillingInput? {
        val warranty = warrantyDays.ifEmpty { "0" }.toIntOrNull() ?: return null
        val input = BillingInput(
            laborCost = laborCost.toMoney(),
            discount = discount.toMoney(),
            warrantyDays = warranty
        )
        return input.takeIf { runCatching { ServiceWorkflow.validate(it) }.isSuccess }
    }

    companion object {
        /**
         * Isian awal dialog biaya. Service yang belum pernah selesai memakai estimasi sebagai
         * biaya jasa dan garansi bawaan toko; sesudah itu yang tampil adalah nilai tersimpan.
         */
        fun initial(order: ServiceOrderEntity, defaultWarrantyDays: Int): BillingForm {
            val firstTime = order.completedAt == null && order.laborCost == 0L && order.warrantyDays == 0
            val labor = if (order.laborCost > 0) order.laborCost else order.estimatedCost
            val warranty = if (firstTime) defaultWarrantyDays else order.warrantyDays
            return BillingForm(
                laborCost = if (labor > 0) labor.toString() else "",
                discount = if (order.discount > 0) order.discount.toString() else "",
                warrantyDays = warranty.toString()
            )
        }
    }
}

/** Perlu mengisi biaya final: pertama kali Selesai/Diambil, dan belum pernah ada penyelesaian. */
fun needsBillingFor(order: ServiceOrderEntity, target: ServiceStatus): Boolean =
    (target == ServiceStatus.DONE || target == ServiceStatus.PICKED_UP) && order.completedAt == null

/** Nilai pengisi placeholder pesan WhatsApp untuk service ini. */
fun ServiceOrderDetail.messageValues(shopName: String): Map<String, String> = mapOf(
    "nama" to customer.name,
    "nomor_service" to order.serviceNumber,
    "tipe_hp" to "${order.brand} ${order.model}",
    "estimasi" to formatRupiah(order.estimatedCost),
    "total" to formatRupiah(totalCost),
    "sisa" to formatRupiah(balanceDue.coerceAtLeast(0)),
    "toko" to shopName,
    "garansi_sampai" to (order.warrantyEndsAt?.let { formatDate(it) } ?: "tanpa garansi")
)
