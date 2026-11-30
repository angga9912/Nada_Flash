package id.nadaflash.app.data.local.entity

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

/**
 * Foto kondisi HP saat masuk (boleh lebih dari satu).
 *
 * Database hanya menyimpan PATH; file gambarnya ada di penyimpanan internal aplikasi
 * (filesDir/photos/...). Karena itu backup (Tahap 6) harus menyertakan folder foto
 * selain file database.
 */
@Entity(
    tableName = "service_photos",
    foreignKeys = [
        ForeignKey(
            entity = ServiceOrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["serviceOrderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["serviceOrderId"])]
)
data class ServicePhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val serviceOrderId: Long,
    /** Path RELATIF terhadap filesDir (mis. "photos/SRV-20261130-001_1.jpg"), agar tahan restore. */
    val filePath: String,
    val createdAt: Long = System.currentTimeMillis()
)
