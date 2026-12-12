package id.nadaflash.app.domain.dashboard

import id.nadaflash.app.data.local.entity.SparepartEntity
import id.nadaflash.app.data.local.relation.ServiceListItem
import id.nadaflash.app.data.local.relation.StatusCount
import id.nadaflash.app.data.local.relation.UnpaidSummary
import id.nadaflash.app.domain.model.ServiceStatus

/** Jumlah service yang sedang ada di toko, dikelompokkan seperti di kartu Beranda. */
data class StatusSummary(
    val received: Int = 0,
    val diagnosing: Int = 0,
    /** Menunggu konfirmasi pelanggan + menunggu sparepart. */
    val waiting: Int = 0,
    val inProgress: Int = 0,
    /** Selesai, belum diambil. */
    val ready: Int = 0
) {
    val active: Int get() = received + diagnosing + waiting + inProgress + ready
}

/** Potongan daftar untuk kartu: [items] paling banyak sejumlah batas, [hasMore] bila masih ada sisanya. */
data class Preview<T>(
    val items: List<T> = emptyList(),
    val hasMore: Boolean = false
) {
    val isEmpty: Boolean get() = items.isEmpty()
}

/** Seluruh angka dan daftar Beranda pada satu saat. */
data class DashboardSnapshot(
    val status: StatusSummary = StatusSummary(),
    /** Uang masuk bersih hari ini (dasar kas, menurut tanggal bayar). */
    val incomeToday: Long = 0,
    val incomeMonth: Long = 0,
    val intakeToday: Int = 0,
    val readyForPickup: Preview<ServiceListItem> = Preview(),
    /** Melewati tanggal estimasi selesai dan belum selesai. */
    val overdue: Preview<ServiceListItem> = Preview(),
    val unpaid: UnpaidSummary = UnpaidSummary(0, 0),
    val lowStock: Preview<SparepartEntity> = Preview(),
    val lowStockCount: Int = 0,
    val warrantyEnding: Preview<ServiceListItem> = Preview()
) {
    /** Ada sesuatu yang perlu ditindaklanjuti (kartu "Perlu perhatian" ditampilkan). */
    val needsAttention: Boolean
        get() = !readyForPickup.isEmpty || !overdue.isEmpty || unpaid.serviceCount > 0 ||
            lowStockCount > 0 || !warrantyEnding.isEmpty
}

object DashboardLogic {

    /** Status yang dihitung sebagai "terlambat" bila estimasinya lewat: belum selesai dikerjakan. */
    val OVERDUE_STATUSES: List<ServiceStatus> = ServiceStatus.ACTIVE.filter { it != ServiceStatus.DONE }

    /** Status yang dihitung dalam piutang. */
    val UNPAID_STATUSES: List<ServiceStatus> = listOf(ServiceStatus.DONE, ServiceStatus.PICKED_UP)

    fun summarize(counts: List<StatusCount>): StatusSummary {
        fun of(vararg statuses: ServiceStatus): Int =
            counts.filter { it.status in statuses }.sumOf { it.total }
        return StatusSummary(
            received = of(ServiceStatus.RECEIVED),
            diagnosing = of(ServiceStatus.DIAGNOSING),
            waiting = of(ServiceStatus.WAITING_CONFIRMATION, ServiceStatus.WAITING_PARTS),
            inProgress = of(ServiceStatus.IN_PROGRESS),
            ready = of(ServiceStatus.DONE)
        )
    }

    /** Ambil [limit] pertama; [hasMore] true bila daftar aslinya lebih panjang. */
    fun <T> preview(list: List<T>, limit: Int): Preview<T> =
        Preview(items = list.take(limit), hasMore = list.size > limit)
}
