package id.nadaflash.app.data.repository

import id.nadaflash.app.data.local.dao.ShopProfileDao
import id.nadaflash.app.data.local.entity.ShopProfileEntity
import id.nadaflash.app.domain.model.ShopProfileInput
import id.nadaflash.app.domain.util.ShopProfileRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Profil toko (satu baris). Baris belum ada = nilai bawaan [ShopProfileEntity]. Menyimpan
 * selalu menulis ke id tetap dan mempertahankan logo yang sudah ada.
 */
@Singleton
class ShopProfileRepository @Inject constructor(
    private val dao: ShopProfileDao
) {
    fun observe(): Flow<ShopProfileEntity> = dao.observe().map { it ?: ShopProfileEntity() }

    suspend fun get(): ShopProfileEntity = dao.get() ?: ShopProfileEntity()

    /** @throws IllegalArgumentException bila isian tidak valid (lihat [ShopProfileRules]) */
    suspend fun save(input: ShopProfileInput) {
        val clean = ShopProfileRules.clean(input)
        val current = get()
        dao.save(
            current.copy(
                id = ShopProfileEntity.SINGLETON_ID,
                name = clean.name,
                address = clean.address,
                phone = clean.phone,
                receiptFooter = clean.receiptFooter,
                termsAndConditions = clean.termsAndConditions,
                defaultWarrantyDays = clean.defaultWarrantyDays
            )
        )
    }
}
