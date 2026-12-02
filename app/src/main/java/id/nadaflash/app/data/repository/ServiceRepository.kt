package id.nadaflash.app.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import id.nadaflash.app.data.local.dao.ServiceOrderDao
import id.nadaflash.app.data.local.relation.ServiceListItem
import id.nadaflash.app.data.local.relation.ServiceOrderDetail
import id.nadaflash.app.domain.model.ServiceStatus
import id.nadaflash.app.domain.util.PhoneNumber
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Akses data service (bacaan). Penerimaan service ada di [ServiceIntakeRepository];
 * perubahan status, catatan, biaya, dan foto ada di [ServiceDetailRepository].
 */
@Singleton
class ServiceRepository @Inject constructor(
    private val serviceOrderDao: ServiceOrderDao
) {
    /** Satu service lengkap (pelanggan, foto, riwayat, sparepart, pembayaran); null bila tidak ada. */
    fun observeDetail(serviceId: Long): Flow<ServiceOrderDetail?> =
        serviceOrderDao.observeDetail(serviceId)

    /** Riwayat service satu pelanggan, terbaru di atas. */
    fun observeListByCustomer(customerId: Long): Flow<List<ServiceListItem>> =
        serviceOrderDao.observeListByCustomer(customerId)

    /**
     * Daftar service berhalaman. [query] cocok sebagian pada nomor service, IMEI, nama,
     * nomor HP pelanggan, atau "merek tipe"; kosong = semua.
     */
    fun pagingList(statuses: List<ServiceStatus>, query: String): Flow<PagingData<ServiceListItem>> =
        Pager(PagingConfig(pageSize = PAGE_SIZE, enablePlaceholders = false)) {
            serviceOrderDao.pagingList(statuses, searchKey(query))
        }.flow

    /**
     * Teks apa adanya (nomor service "SRV-20261201-001" dan IMEI harus tetap utuh), kecuali
     * nomor berawalan internasional yang disamakan dengan bentuk simpan (+62 812 -> 0812).
     */
    private fun searchKey(query: String): String {
        val text = query.trim()
        return if (text.startsWith("+") || text.startsWith("0062")) PhoneNumber.searchKey(text) else text
    }

    private companion object {
        const val PAGE_SIZE = 30
    }
}
