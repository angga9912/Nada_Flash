package id.nadaflash.app.domain.report

import id.nadaflash.app.data.local.relation.ActivityCounts
import id.nadaflash.app.data.local.relation.MethodTotal
import id.nadaflash.app.data.local.relation.PaymentTime
import id.nadaflash.app.data.local.relation.PaymentTotals
import id.nadaflash.app.data.local.relation.RealizedTotals
import id.nadaflash.app.data.local.relation.ServiceReportRow
import id.nadaflash.app.domain.model.PaymentMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class ReportLogicTest {

    private val jakarta: ZoneId = ZoneId.of("Asia/Jakarta")

    private fun at(y: Int, m: Int, d: Int, h: Int = 12): Long =
        ZonedDateTime.of(y, m, d, h, 0, 0, 0, jakarta).toInstant().toEpochMilli()

    private fun range(start: LocalDate, end: LocalDate) = ReportRange(start, end, jakarta)

    @Test
    fun harian_satuBatangPerHariTermasukYangKosong() {
        val r = range(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 5))
        val series = ReportLogic.incomeSeries(
            r,
            listOf(PaymentTime(at(2026, 12, 1), 100_000), PaymentTime(at(2026, 12, 3), 50_000), PaymentTime(at(2026, 12, 3, 20), 25_000))
        )
        assertEquals(BucketGranularity.DAY, series.granularity)
        assertEquals(5, series.buckets.size)
        assertEquals(listOf(100_000L, 0L, 75_000L, 0L, 0L), series.buckets.map { it.total })
        assertEquals(LocalDate.of(2026, 12, 1), series.buckets.first().startDate)
        assertEquals(LocalDate.of(2026, 12, 3), series.peak?.startDate)
        assertEquals(100_000L, series.peak?.total)
    }

    @Test
    fun harian_pengembalianMengurangiBatangHariItu() {
        val r = range(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 2))
        val series = ReportLogic.incomeSeries(
            r,
            listOf(PaymentTime(at(2026, 12, 1), 200_000), PaymentTime(at(2026, 12, 1, 18), -50_000))
        )
        assertEquals(150_000L, series.buckets[0].total)
    }

    @Test
    fun harian_batasTengahMalamMengikutiZonaWaktu() {
        val r = range(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 2))
        // 23:59 tanggal 1 dan 00:00 tanggal 2 menurut Jakarta.
        val series = ReportLogic.incomeSeries(
            r,
            listOf(PaymentTime(at(2026, 12, 1, 23) + 59 * 60_000L, 10_000), PaymentTime(at(2026, 12, 2, 0), 20_000))
        )
        assertEquals(listOf(10_000L, 20_000L), series.buckets.map { it.total })
    }

    @Test
    fun pembayaranDiLuarPeriodeDiabaikan() {
        val r = range(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 11))
        val series = ReportLogic.incomeSeries(
            r,
            listOf(PaymentTime(at(2026, 12, 9, 23), 999), PaymentTime(at(2026, 12, 12, 0), 999), PaymentTime(at(2026, 12, 10), 5))
        )
        assertEquals(listOf(5L, 0L), series.buckets.map { it.total })
    }

    @Test
    fun tigaPuluhSatuHariMasihHarian_tigaPuluhDuaJadiBulanan() {
        val daily = ReportLogic.incomeSeries(range(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)), emptyList())
        assertEquals(BucketGranularity.DAY, daily.granularity)
        assertEquals(31, daily.buckets.size)

        val monthly = ReportLogic.incomeSeries(range(LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 31)), emptyList())
        assertEquals(BucketGranularity.MONTH, monthly.granularity)
        assertEquals(listOf(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 1)), monthly.buckets.map { it.startDate })
    }

    @Test
    fun bulanan_menjumlahkanPerBulanDanMelewatiGantiTahun() {
        val r = range(LocalDate.of(2026, 11, 15), LocalDate.of(2027, 1, 20))
        val series = ReportLogic.incomeSeries(
            r,
            listOf(
                PaymentTime(at(2026, 11, 20), 100),
                PaymentTime(at(2026, 11, 30), 50),
                PaymentTime(at(2027, 1, 2), 7)
            )
        )
        assertEquals(BucketGranularity.MONTH, series.granularity)
        assertEquals(listOf(150L, 0L, 7L), series.buckets.map { it.total })
        assertEquals(
            listOf(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1)),
            series.buckets.map { it.startDate }
        )
    }

    @Test
    fun tanpaPemasukan_tidakAdaPuncak() {
        val series = ReportLogic.incomeSeries(range(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3)), emptyList())
        assertNull(series.peak)
    }

    @Test
    fun completeMethods_semuaMetodeAdaUrutEnumDanYangKosongNol() {
        val result = ReportLogic.completeMethods(
            listOf(MethodTotal(PaymentMethod.QRIS, 30_000), MethodTotal(PaymentMethod.CASH, 70_000))
        )
        assertEquals(PaymentMethod.entries, result.map { it.method })
        assertEquals(70_000L, result.first { it.method == PaymentMethod.CASH }.total)
        assertEquals(0L, result.first { it.method == PaymentMethod.TRANSFER }.total)
        assertEquals(30_000L, result.first { it.method == PaymentMethod.QRIS }.total)
    }

    @Test
    fun completeMethods_kosong() {
        val result = ReportLogic.completeMethods(emptyList())
        assertEquals(PaymentMethod.entries.size, result.size)
        assertTrue(result.all { it.total == 0L })
    }

    // ---------- proyeksi turunan ----------

    @Test
    fun paymentTotals_netDikurangiPengembalian() {
        assertEquals(850_000L, PaymentTotals(received = 1_000_000, refunded = 150_000, paymentCount = 6).net)
    }

    @Test
    fun realized_omzetLabaDanMargin() {
        val r = RealizedTotals(serviceCount = 3, laborNet = 300_000, partsSell = 700_000, partsCost = 400_000)
        assertEquals(1_000_000L, r.revenue)
        assertEquals(600_000L, r.grossProfit)
        assertEquals(60.0, r.marginPercent!!, 0.0001)
    }

    @Test
    fun realized_omzetNolTidakAdaMargin() {
        val r = RealizedTotals(0, 0, 0, 0)
        assertEquals(0L, r.grossProfit)
        assertNull(r.marginPercent)
    }

    @Test
    fun realized_rugiTetapDihitung() {
        val r = RealizedTotals(1, laborNet = 0, partsSell = 100_000, partsCost = 150_000)
        assertEquals(-50_000L, r.grossProfit)
        assertEquals(-50.0, r.marginPercent!!, 0.0001)
    }

    @Test
    fun serviceReportRow_omzetDanLaba() {
        val row = ServiceReportRow(
            serviceNumber = "SRV-1", customerName = "Budi", brand = "Samsung", model = "A12",
            createdAt = 0, pickedUpAt = 1, laborCost = 100_000, discount = 10_000,
            partsSell = 250_000, partsCost = 180_000
        )
        assertEquals(340_000L, row.revenue)
        assertEquals(160_000L, row.profit)
    }

    @Test
    fun summary_isEmpty() {
        val empty = ReportSummary(
            range = range(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 2)),
            payments = PaymentTotals(0, 0, 0),
            methods = ReportLogic.completeMethods(emptyList()),
            income = IncomeSeries(BucketGranularity.DAY, emptyList()),
            realized = RealizedTotals(0, 0, 0, 0),
            activity = ActivityCounts(0, 0, 0),
            topParts = emptyList(),
            topBrands = emptyList()
        )
        assertTrue(empty.isEmpty)
        assertFalse(empty.copy(activity = ActivityCounts(1, 0, 0)).isEmpty)
        assertFalse(empty.copy(payments = PaymentTotals(10, 0, 1)).isEmpty)
        assertNotNull(empty.income)
    }
}
