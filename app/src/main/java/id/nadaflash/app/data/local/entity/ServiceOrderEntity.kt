package id.nadaflash.app.data.local.entity

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import id.nadaflash.app.domain.model.ScreenLockType
import id.nadaflash.app.domain.model.ServiceStatus

/**
 * Satu transaksi penerimaan service HP.
 *
 * Konvensi data (berlaku untuk semua tabel):
 * - Uang = Long dalam Rupiah utuh (tanpa desimal) -> tidak ada masalah pembulatan.
 * - Waktu = epoch millisecond UTC (Long). Batas "hari ini"/"bulan ini" dihitung di aplikasi
 *   memakai zona waktu perangkat.
 *
 * Yang SENGAJA tidak disimpan di sini (diturunkan dari tabel anak, satu sumber kebenaran):
 * - DP / jumlah terbayar  -> SUM(payments.amount)
 * - Biaya sparepart       -> SUM(service_parts.quantity * sellPrice)
 * - Total tagihan         = laborCost + biaya sparepart - discount
 * - Sisa bayar            = total tagihan - jumlah terbayar
 * Rumus yang sama dipakai di [id.nadaflash.app.data.local.relation.ServiceOrderDetail]
 * dan di query daftar (konstanta LIST_SELECT di ServiceOrderDao.kt); jaga keduanya tetap sinkron.
 */
@Entity(
    tableName = "service_orders",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["serviceNumber"], unique = true),
        Index(value = ["customerId"]),
        Index(value = ["status", "createdAt"]), // filter tab status + urut terbaru
        Index(value = ["createdAt"]),           // daftar "Semua" & laporan per periode
        Index(value = ["imei"]),
        Index(value = ["warrantyEndsAt"])       // pengingat garansi
    ]
)
data class ServiceOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,

    /** Contoh: SRV-20261130-001. Dibuat oleh repository lewat NumberSequenceDao. */
    val serviceNumber: String,
    val customerId: Long,

    // --- Perangkat ---
    val brand: String,
    val model: String,
    val imei: String? = null,

    // --- Kelengkapan saat masuk ---
    val withCharger: Boolean = false,
    val withSimCard: Boolean = false,
    val withMemoryCard: Boolean = false,
    val withCase: Boolean = false,
    /** Kelengkapan lain di luar 4 pilihan di atas (mis. "earphone"). */
    val accessoriesNote: String? = null,
    /** Kondisi fisik saat masuk (mis. "retak sudut kiri atas, lecet di frame"). */
    val physicalCondition: String? = null,
    val complaint: String,

    // --- Kunci layar (opsional) ---
    val screenLockType: ScreenLockType = ScreenLockType.NONE,
    /**
     * PIN/password/pola HP pelanggan. Data sensitif: WAJIB disimpan terenkripsi
     * (AES-GCM dengan kunci di Android Keystore; dikerjakan di Tahap 3), bukan plaintext.
     */
    val screenLockSecret: String? = null,

    // --- Biaya ---
    val estimatedCost: Long = 0,
    val estimatedDoneAt: Long? = null,
    /** Ongkos jasa final (bisa berbeda dari estimasi). */
    val laborCost: Long = 0,
    val discount: Long = 0,

    // --- Status ---
    /** Status saat ini (denormalisasi demi filter cepat). Riwayat lengkap ada di service_logs. */
    val status: ServiceStatus = ServiceStatus.RECEIVED,
    /** Diisi saat status pertama kali menjadi DONE. */
    val completedAt: Long? = null,
    /** Diisi saat status menjadi PICKED_UP. */
    val pickedUpAt: Long? = null,

    // --- Garansi ---
    val warrantyDays: Int = 0,
    /**
     * Berakhirnya garansi = pickedUpAt + warrantyDays hari. Diisi saat status menjadi
     * PICKED_UP (garansi mulai berlaku sejak HP diambil). Null = belum berlaku / tanpa garansi.
     */
    val warrantyEndsAt: Long? = null,

    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
