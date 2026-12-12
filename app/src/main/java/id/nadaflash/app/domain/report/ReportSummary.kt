package id.nadaflash.app.domain.report

import id.nadaflash.app.data.local.relation.ActivityCounts
import id.nadaflash.app.data.local.relation.BrandCount
import id.nadaflash.app.data.local.relation.MethodTotal
import id.nadaflash.app.data.local.relation.PartUsage
import id.nadaflash.app.data.local.relation.PaymentTotals
import id.nadaflash.app.data.local.relation.RealizedTotals
import java.time.LocalDate

/** Satuan batang pada grafik pendapatan. */
enum class BucketGranularity { DAY, MONTH }

/** Pendapatan bersih satu batang grafik; [startDate] = hari itu, atau tanggal 1 untuk bulanan. */
data class IncomeBucket(val startDate: LocalDate, val total: Long)

data class IncomeSeries(
    val granularity: BucketGranularity,
    val buckets: List<IncomeBucket>
) {
    /** Batang tertinggi, atau null bila tidak ada pemasukan sama sekali. */
    val peak: IncomeBucket? get() = buckets.maxByOrNull { it.total }?.takeIf { it.total > 0 }
}

/** Seluruh angka satu periode laporan. */
data class ReportSummary(
    val range: ReportRange,
    val payments: PaymentTotals,
    /** Selalu berisi semua metode bayar, berurutan menurut enum (yang kosong bernilai 0). */
    val methods: List<MethodTotal>,
    val income: IncomeSeries,
    val realized: RealizedTotals,
    val activity: ActivityCounts,
    val topParts: List<PartUsage>,
    val topBrands: List<BrandCount>
) {
    /** Tidak ada satu pun kejadian pada periode ini. */
    val isEmpty: Boolean
        get() = payments.paymentCount == 0 && realized.serviceCount == 0 &&
            activity.received == 0 && activity.completed == 0 && activity.pickedUp == 0
}
