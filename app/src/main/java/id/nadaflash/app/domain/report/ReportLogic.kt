package id.nadaflash.app.domain.report

import id.nadaflash.app.data.local.relation.MethodTotal
import id.nadaflash.app.data.local.relation.PaymentTime
import id.nadaflash.app.domain.model.PaymentMethod
import java.time.Instant
import java.time.LocalDate

object ReportLogic {

    /** Sampai sekian hari grafik berupa batang harian; lebih panjang jadi batang bulanan. */
    const val MAX_DAILY_BARS = 31L

    /** Banyaknya sparepart dan merek teratas yang ditampilkan. */
    const val TOP_LIMIT = 5

    /**
     * Mengelompokkan pembayaran per hari (periode pendek) atau per bulan (periode panjang).
     * Batang kosong tetap dibuat agar grafik tidak berlubang; pembayaran di luar [range] diabaikan.
     * Pengembalian (nominal negatif) mengurangi batang pada hari ia dibayarkan.
     */
    fun incomeSeries(range: ReportRange, payments: List<PaymentTime>): IncomeSeries {
        val granularity = if (range.dayCount <= MAX_DAILY_BARS) BucketGranularity.DAY else BucketGranularity.MONTH

        fun keyOf(date: LocalDate): LocalDate =
            if (granularity == BucketGranularity.DAY) date else date.withDayOfMonth(1)

        val totals = HashMap<LocalDate, Long>()
        for (payment in payments) {
            val date = Instant.ofEpochMilli(payment.paidAt).atZone(range.zone).toLocalDate()
            if (date.isBefore(range.startDate) || date.isAfter(range.endDate)) continue
            totals.merge(keyOf(date), payment.amount) { a, b -> a + b }
        }

        val buckets = ArrayList<IncomeBucket>()
        var cursor = keyOf(range.startDate)
        while (!cursor.isAfter(range.endDate)) {
            buckets.add(IncomeBucket(cursor, totals[cursor] ?: 0L))
            cursor = if (granularity == BucketGranularity.DAY) cursor.plusDays(1) else cursor.plusMonths(1)
        }
        return IncomeSeries(granularity, buckets)
    }

    /** Melengkapi hasil query (yang hanya memuat metode ber-transaksi) dengan semua metode, urut enum. */
    fun completeMethods(found: List<MethodTotal>): List<MethodTotal> =
        PaymentMethod.entries.map { method ->
            MethodTotal(method, found.filter { it.method == method }.sumOf { it.total })
        }
}
