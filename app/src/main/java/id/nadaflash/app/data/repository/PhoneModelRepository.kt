package id.nadaflash.app.data.repository

import id.nadaflash.app.data.local.dao.PhoneModelDao
import id.nadaflash.app.data.local.entity.PhoneModelEntity
import id.nadaflash.app.data.seed.PhoneModelSeed
import javax.inject.Inject
import javax.inject.Singleton

/** Saran otomatis merek/tipe HP; kamus bawaan terisi sekali, lalu belajar dari yang diketik. */
@Singleton
class PhoneModelRepository @Inject constructor(
    private val dao: PhoneModelDao
) {
    /** Isi kamus bawaan bila tabel masih kosong (aman dipanggil berulang). */
    suspend fun ensureSeeded() {
        if (dao.count() == 0) dao.insertAllIgnore(PhoneModelSeed.models())
    }

    suspend fun suggestBrands(query: String, limit: Int = DEFAULT_LIMIT): List<String> =
        dao.suggestBrands(query.trim(), limit)

    /** Saran tipe untuk [brand]; kosong bila merek belum diisi. */
    suspend fun suggestModels(brand: String, query: String, limit: Int = DEFAULT_LIMIT): List<String> {
        val cleanBrand = brand.trim()
        if (cleanBrand.isEmpty()) return emptyList()
        return dao.suggestModels(cleanBrand, query.trim(), limit)
    }

    /**
     * Catat pemakaian pasangan merek-tipe: yang belum ada ditambahkan sebagai tipe buatan
     * pengguna, yang sudah ada dinaikkan hitungannya agar muncul lebih atas.
     */
    suspend fun recordUsage(brand: String, model: String) {
        val cleanBrand = brand.trim()
        val cleanModel = model.trim()
        if (cleanBrand.isEmpty() || cleanModel.isEmpty()) return
        val insertedId = dao.insertIgnore(
            PhoneModelEntity(brand = cleanBrand, model = cleanModel, usageCount = 1, isCustom = true)
        )
        if (insertedId == -1L) dao.incrementUsage(cleanBrand, cleanModel)
    }

    private companion object {
        const val DEFAULT_LIMIT = 8
    }
}
