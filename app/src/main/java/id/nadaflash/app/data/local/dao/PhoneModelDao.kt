package id.nadaflash.app.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import id.nadaflash.app.data.local.entity.PhoneModelEntity

/** Sumber saran otomatis merek/tipe HP di form penerimaan service. */
@Dao
interface PhoneModelDao {

    /** Seed daftar bawaan; baris yang sudah ada (brand+model sama, tanpa beda kapital) dilewati. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(models: List<PhoneModelEntity>)

    /** Mengembalikan id baru, atau -1 bila pasangan brand+model sudah ada. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(model: PhoneModelEntity): Long

    @Query("UPDATE phone_models SET usageCount = usageCount + 1 WHERE brand = :brand AND model = :model")
    suspend fun incrementUsage(brand: String, model: String)

    @Query("SELECT COUNT(*) FROM phone_models")
    suspend fun count(): Int

    /** Saran merek berdasarkan awalan ketikan; merek paling sering dipakai di atas. */
    @Query(
        """
        SELECT brand FROM phone_models
        WHERE brand LIKE :query || '%'
        GROUP BY brand
        ORDER BY SUM(usageCount) DESC, brand
        LIMIT :limit
        """
    )
    suspend fun suggestBrands(query: String, limit: Int): List<String>

    /** Saran tipe untuk merek terpilih; tipe paling sering dipakai di atas. */
    @Query(
        """
        SELECT model FROM phone_models
        WHERE brand = :brand AND model LIKE '%' || :query || '%'
        ORDER BY usageCount DESC, model
        LIMIT :limit
        """
    )
    suspend fun suggestModels(brand: String, query: String, limit: Int): List<String>
}
