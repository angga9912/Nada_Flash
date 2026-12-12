package id.nadaflash.app.data.local.relation

import id.nadaflash.app.domain.model.ServiceStatus

/**
 * Baris ringan untuk DAFTAR service (hasil JOIN + subquery agregat), bukan entity penuh.
 * Dipakai bersama Paging 3 agar daftar tetap lancar walau datanya 10.000+ baris:
 * hanya kolom yang tampil di kartu daftar yang dibaca.
 */
data class ServiceListItem(
    val id: Long,
    val serviceNumber: String,
    val customerName: String,
    val customerPhone: String,
    val brand: String,
    val model: String,
    val status: ServiceStatus,
    val createdAt: Long,
    val estimatedDoneAt: Long?,
    val warrantyEndsAt: Long?,
    /** jasa + sparepart - diskon */
    val totalCost: Long,
    /** SUM(payments.amount) */
    val totalPaid: Long
) {
    val balanceDue: Long get() = totalCost - totalPaid
}

/** Baris ringan untuk daftar pelanggan, lengkap dengan ringkasan riwayatnya. */
data class CustomerListItem(
    val id: Long,
    val name: String,
    val phone: String,
    val serviceCount: Int,
    /** Waktu service terakhir; null bila pelanggan belum pernah service. */
    val lastServiceAt: Long?
)

/** Jumlah service per status (untuk kartu ringkasan Beranda). */
data class StatusCount(
    val status: ServiceStatus,
    val total: Int
)

/** Service yang sudah selesai/diambil tetapi belum lunas: berapa banyak dan total sisanya. */
data class UnpaidSummary(
    val serviceCount: Int,
    val totalDue: Long
)
