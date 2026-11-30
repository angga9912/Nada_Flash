package id.nadaflash.app.data.local.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import id.nadaflash.app.data.local.entity.NumberSequenceEntity

/**
 * Dibuat sebagai abstract class (bukan interface) karena [next] adalah fungsi bertubuh
 * yang membungkus baca + tulis dalam satu transaksi.
 */
@Dao
abstract class NumberSequenceDao {

    @Query("SELECT lastValue FROM number_sequences WHERE prefix = :prefix")
    abstract suspend fun getLastValue(prefix: String): Int?

    @Upsert
    abstract suspend fun upsert(sequence: NumberSequenceEntity)

    /**
     * Ambil urutan berikutnya untuk kunci harian [prefix] (mulai dari 1) dan simpan.
     * Atomik: dua pemanggilan beruntun tidak akan pernah mendapat angka yang sama.
     * Panggil di dalam transaksi pembuatan service agar bila insert service gagal,
     * angkanya ikut dibatalkan (tidak ada nomor bolong).
     */
    @Transaction
    open suspend fun next(prefix: String): Int {
        val next = (getLastValue(prefix) ?: 0) + 1
        upsert(NumberSequenceEntity(prefix = prefix, lastValue = next))
        return next
    }
}
