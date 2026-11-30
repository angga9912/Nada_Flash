package id.nadaflash.app.data.local.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

/**
 * Kamus merek/tipe HP untuk saran otomatis di form penerimaan service.
 *
 * - Diisi awal dari daftar bawaan (seed, Tahap 3) lalu "belajar": merek/tipe baru yang
 *   diketik pemilik otomatis ditambahkan ([isCustom] = true).
 * - [usageCount] naik tiap kali dipakai, sehingga tipe yang sering masuk muncul paling atas.
 * - Kolom brand & model memakai collation NOCASE: "samsung" dan "Samsung" dianggap sama,
 *   baik untuk indeks unik maupun perbandingan "=".
 */
@Entity(
    tableName = "phone_models",
    indices = [Index(value = ["brand", "model"], unique = true)]
)
data class PhoneModelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val brand: String,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val model: String,
    val usageCount: Int = 0,
    val isCustom: Boolean = false
)
