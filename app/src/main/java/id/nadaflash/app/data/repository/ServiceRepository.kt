package id.nadaflash.app.data.repository

import id.nadaflash.app.data.local.dao.ServiceOrderDao
import id.nadaflash.app.data.local.relation.ServiceListItem
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Akses data service. Tahap 3A baru berisi bacaan yang dibutuhkan layar pelanggan;
 * penerimaan service, perubahan status, dan catatan ditambahkan di Tahap 3B/3C.
 */
@Singleton
class ServiceRepository @Inject constructor(
    private val serviceOrderDao: ServiceOrderDao
) {
    /** Riwayat service satu pelanggan, terbaru di atas. */
    fun observeListByCustomer(customerId: Long): Flow<List<ServiceListItem>> =
        serviceOrderDao.observeListByCustomer(customerId)
}
