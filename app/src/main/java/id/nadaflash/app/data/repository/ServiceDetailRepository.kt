package id.nadaflash.app.data.repository

import id.nadaflash.app.data.local.dao.ServicePhotoDao
import id.nadaflash.app.data.local.dao.ServiceWorkflowDao
import id.nadaflash.app.data.local.dao.ShopProfileDao
import id.nadaflash.app.data.local.entity.ServiceLogEntity
import id.nadaflash.app.data.local.entity.ServiceOrderEntity
import id.nadaflash.app.data.local.entity.ServicePhotoEntity
import id.nadaflash.app.data.local.entity.ShopProfileEntity
import id.nadaflash.app.domain.model.BillingInput
import id.nadaflash.app.domain.model.ServiceStatus
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Perubahan pada service yang sudah diterima: status, catatan, biaya + garansi, dan foto.
 * Pembacaan detail ada di [ServiceRepository.observeDetail].
 *
 * Semua fungsi menolak masukan tidak valid dengan [IllegalArgumentException] (pesannya
 * berbahasa Indonesia dan aman ditampilkan); ViewModel yang menangkapnya.
 */
@Singleton
class ServiceDetailRepository @Inject constructor(
    private val workflowDao: ServiceWorkflowDao,
    private val photoDao: ServicePhotoDao,
    private val shopProfileDao: ShopProfileDao
) {
    /** Ganti status dan catat di riwayat. [billing] diisi bila biaya/garansi diubah bersamaan. */
    suspend fun changeStatus(
        orderId: Long,
        newStatus: ServiceStatus,
        note: String? = null,
        billing: BillingInput? = null,
        now: Long = System.currentTimeMillis()
    ): ServiceOrderEntity =
        workflowDao.changeStatus(orderId, newStatus, note.cleaned(), billing, now)

    suspend fun addNote(
        orderId: Long,
        note: String,
        now: Long = System.currentTimeMillis()
    ): ServiceLogEntity =
        workflowDao.addNote(orderId, note.trim(), now)

    suspend fun updateBilling(
        orderId: Long,
        billing: BillingInput,
        now: Long = System.currentTimeMillis()
    ): ServiceOrderEntity =
        workflowDao.updateBilling(orderId, billing, now)

    /** Mencatat foto yang file-nya sudah tersimpan; [relativePath] relatif terhadap filesDir. */
    suspend fun addPhoto(
        orderId: Long,
        relativePath: String,
        now: Long = System.currentTimeMillis()
    ): Long {
        require(relativePath.isNotBlank()) { "Lokasi foto kosong." }
        return photoDao.insert(
            ServicePhotoEntity(serviceOrderId = orderId, filePath = relativePath, createdAt = now)
        )
    }

    /** Menghapus barisnya saja; pemanggil menghapus file gambarnya. */
    suspend fun deletePhoto(photo: ServicePhotoEntity) = photoDao.delete(photo)

    /** Garansi bawaan toko (hari), dipakai sebagai isian awal saat service selesai. */
    suspend fun defaultWarrantyDays(): Int = shopProfile().defaultWarrantyDays

    suspend fun shopName(): String = shopProfile().name

    private suspend fun shopProfile(): ShopProfileEntity = shopProfileDao.get() ?: ShopProfileEntity()

    private fun String?.cleaned(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
}
