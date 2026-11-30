package id.nadaflash.app.data.local.entity

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import id.nadaflash.app.domain.model.ServiceLogType
import id.nadaflash.app.domain.model.ServiceStatus

/**
 * Riwayat service: perubahan status + catatan pengerjaan dalam satu garis waktu.
 * Baris log tidak pernah diubah (append-only); hanya terhapus bila service-nya dihapus.
 */
@Entity(
    tableName = "service_logs",
    foreignKeys = [
        ForeignKey(
            entity = ServiceOrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["serviceOrderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    // Awalan kolom pertama (serviceOrderId) juga melayani lookup FK.
    indices = [Index(value = ["serviceOrderId", "createdAt"])]
)
data class ServiceLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val serviceOrderId: Long,
    val type: ServiceLogType,
    /** Status service PADA SAAT entri dibuat (untuk NOTE = status yang sedang berjalan). */
    val status: ServiceStatus,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
