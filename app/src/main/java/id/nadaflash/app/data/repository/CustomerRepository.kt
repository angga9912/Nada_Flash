package id.nadaflash.app.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import id.nadaflash.app.data.local.dao.CustomerDao
import id.nadaflash.app.data.local.entity.CustomerEntity
import id.nadaflash.app.data.local.relation.CustomerListItem
import id.nadaflash.app.domain.util.PhoneNumber
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/** Hasil menyimpan pelanggan: berhasil, atau ditolak karena nomor + nama sudah terdaftar. */
sealed interface CustomerSaveResult {
    data class Saved(val id: Long) : CustomerSaveResult
    data class Duplicate(val existing: CustomerEntity) : CustomerSaveResult
}

@Singleton
class CustomerRepository @Inject constructor(
    private val customerDao: CustomerDao
) {
    fun observe(customerId: Long): Flow<CustomerEntity?> = customerDao.observeById(customerId)

    suspend fun getById(id: Long): CustomerEntity? = customerDao.getById(id)

    /** Daftar pelanggan berhalaman; [query] = nama atau nomor HP (boleh kosong). */
    fun pagingList(query: String): Flow<PagingData<CustomerListItem>> =
        Pager(PagingConfig(pageSize = PAGE_SIZE, enablePlaceholders = false)) {
            customerDao.pagingList(PhoneNumber.searchKey(query))
        }.flow

    /** Saran pelanggan (hasil sedikit) untuk form service baru. */
    suspend fun search(query: String, limit: Int = 20): List<CustomerEntity> =
        customerDao.search(PhoneNumber.searchKey(query), limit)

    /**
     * Tambah pelanggan baru. Ditolak ([CustomerSaveResult.Duplicate]) hanya bila nomor DAN nama
     * sama dengan pelanggan yang sudah ada; nomor sama dengan nama berbeda (keluarga) diizinkan.
     */
    suspend fun create(name: String, phone: String, notes: String?): CustomerSaveResult {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Nama pelanggan wajib diisi" }
        val cleanPhone = PhoneNumber.normalize(phone)

        customerDao.findDuplicate(cleanPhone, cleanName, excludeId = 0)?.let {
            return CustomerSaveResult.Duplicate(it)
        }
        val id = customerDao.insert(
            CustomerEntity(name = cleanName, phone = cleanPhone, notes = notes.cleanOrNull())
        )
        return CustomerSaveResult.Saved(id)
    }

    /** Untuk form service baru: pakai pelanggan yang sama bila sudah ada, kalau belum buat baru. */
    suspend fun createOrGet(name: String, phone: String, notes: String?): Long =
        when (val result = create(name, phone, notes)) {
            is CustomerSaveResult.Saved -> result.id
            is CustomerSaveResult.Duplicate -> result.existing.id
        }

    suspend fun update(customer: CustomerEntity): CustomerSaveResult {
        val cleanName = customer.name.trim()
        require(cleanName.isNotEmpty()) { "Nama pelanggan wajib diisi" }
        val cleanPhone = PhoneNumber.normalize(customer.phone)

        customerDao.findDuplicate(cleanPhone, cleanName, excludeId = customer.id)?.let {
            return CustomerSaveResult.Duplicate(it)
        }
        customerDao.update(
            customer.copy(
                name = cleanName,
                phone = cleanPhone,
                notes = customer.notes.cleanOrNull(),
                updatedAt = System.currentTimeMillis()
            )
        )
        return CustomerSaveResult.Saved(customer.id)
    }

    /** Hapus pelanggan. Mengembalikan false (tanpa menghapus) bila pelanggan sudah punya service. */
    suspend fun delete(customer: CustomerEntity): Boolean {
        if (customerDao.countServices(customer.id) > 0) return false
        customerDao.delete(customer)
        return true
    }

    private companion object {
        const val PAGE_SIZE = 30
    }
}

private fun String?.cleanOrNull(): String? = this?.trim()?.ifBlank { null }
