package id.nadaflash.app.data.local.entity

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * Penghitung urutan nomor service per hari.
 *
 * [prefix] = kunci harian, mis. "SRV-20261130"; [lastValue] = urutan terakhir yang dipakai.
 * Dengan tabel terpisah, nomor tidak terpakai ulang walaupun service terakhir hari itu
 * dihapus (berbeda dengan pendekatan MAX(serviceNumber)).
 */
@Entity(tableName = "number_sequences")
data class NumberSequenceEntity(
    @PrimaryKey val prefix: String,
    val lastValue: Int
)
