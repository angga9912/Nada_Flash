package id.nadaflash.app.data.local.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import id.nadaflash.app.data.local.entity.ShopProfileEntity
import kotlinx.coroutines.flow.Flow

/**
 * Profil toko hanya satu baris (id = 1). Saat menyimpan, repository harus selalu memakai
 * id = ShopProfileEntity.SINGLETON_ID. Baris belum ada -> repository memakai nilai default.
 */
@Dao
interface ShopProfileDao {

    @Query("SELECT * FROM shop_profile WHERE id = 1")
    fun observe(): Flow<ShopProfileEntity?>

    @Query("SELECT * FROM shop_profile WHERE id = 1")
    suspend fun get(): ShopProfileEntity?

    @Upsert
    suspend fun save(profile: ShopProfileEntity)
}
