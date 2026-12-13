package id.nadaflash.app.domain.report

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class ReportRangeTest {

    private val jakarta: ZoneId = ZoneId.of("Asia/Jakarta")
    private val newYork: ZoneId = ZoneId.of("America/New_York")
    private val today: LocalDate = LocalDate.of(2026, 12, 13)

    private fun ms(zone: ZoneId, y: Int, m: Int, d: Int): Long =
        ZonedDateTime.of(y, m, d, 0, 0, 0, 0, zone).toInstant().toEpochMilli()

    private fun preset(p: ReportPreset, custom: ReportRange? = null) =
        ReportRanges.forPreset(p, today, jakarta, custom)

    @Test
    fun hariIni_satuHari() {
        val r = preset(ReportPreset.TODAY)
        assertEquals(today, r.startDate)
        assertEquals(today, r.endDate)
        assertEquals(1L, r.dayCount)
        assertTrue(r.isSingleDay)
    }

    @Test
    fun tujuhHari_termasukHariIni() {
        val r = preset(ReportPreset.LAST_7_DAYS)
        assertEquals(LocalDate.of(2026, 12, 7), r.startDate)
        assertEquals(today, r.endDate)
        assertEquals(7L, r.dayCount)
    }

    @Test
    fun bulanIni_dariTanggalSatuSampaiHariIni() {
        val r = preset(ReportPreset.THIS_MONTH)
        assertEquals(LocalDate.of(2026, 12, 1), r.startDate)
        assertEquals(today, r.endDate)
    }

    @Test
    fun bulanLalu_seluruhBulanSebelumnya() {
        val r = preset(ReportPreset.LAST_MONTH)
        assertEquals(LocalDate.of(2026, 11, 1), r.startDate)
        assertEquals(LocalDate.of(2026, 11, 30), r.endDate)
        assertEquals(30L, r.dayCount)
    }

    @Test
    fun bulanLalu_dariJanuariKeDesemberTahunSebelumnya() {
        val r = ReportRanges.forPreset(ReportPreset.LAST_MONTH, LocalDate.of(2027, 1, 5), jakarta)
        assertEquals(LocalDate.of(2026, 12, 1), r.startDate)
        assertEquals(LocalDate.of(2026, 12, 31), r.endDate)
    }

    @Test
    fun bulanLalu_februariKabisat() {
        val r = ReportRanges.forPreset(ReportPreset.LAST_MONTH, LocalDate.of(2028, 3, 10), jakarta)
        assertEquals(LocalDate.of(2028, 2, 1), r.startDate)
        assertEquals(LocalDate.of(2028, 2, 29), r.endDate)
    }

    @Test
    fun tahunIni_dariSatuJanuariSampaiHariIni() {
        val r = preset(ReportPreset.THIS_YEAR)
        assertEquals(LocalDate.of(2026, 1, 1), r.startDate)
        assertEquals(today, r.endDate)
    }

    @Test
    fun custom_memakaiRentangYangDipilihDenganZonaTerbaru() {
        val chosen = ReportRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 15), newYork)
        val r = preset(ReportPreset.CUSTOM, chosen)
        assertEquals(chosen.startDate, r.startDate)
        assertEquals(chosen.endDate, r.endDate)
        assertEquals(jakarta, r.zone)
    }

    @Test
    fun custom_belumDipilih_awalBulanSampaiHariIni() {
        val r = preset(ReportPreset.CUSTOM)
        assertEquals(LocalDate.of(2026, 12, 1), r.startDate)
        assertEquals(today, r.endDate)
    }

    @Test
    fun between_menukarTanggalTerbalik() {
        val r = ReportRanges.between(LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 10), jakarta)
        assertEquals(LocalDate.of(2026, 12, 10), r.startDate)
        assertEquals(LocalDate.of(2026, 12, 20), r.endDate)
        assertEquals(11L, r.dayCount)
    }

    @Test
    fun rentangTerbalik_ditolak() {
        assertThrows(IllegalArgumentException::class.java) {
            ReportRange(LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 10), jakarta)
        }
    }

    @Test
    fun batasMilidetik_awalHariPertamaSampaiSebelumHariBerikutnya() {
        val r = ReportRange(LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 13), jakarta)
        assertEquals(ms(jakarta, 2026, 12, 12), r.fromMillis)
        assertEquals(ms(jakarta, 2026, 12, 14), r.toMillis)
    }

    @Test
    fun batasMilidetik_amanSaatGantiJamMusimPanas() {
        // 8 Mar 2026 di New York hanya 23 jam; batas tetap tengah malam lokal.
        val r = ReportRange(LocalDate.of(2026, 3, 8), LocalDate.of(2026, 3, 8), newYork)
        assertEquals(23 * 3_600_000L, r.toMillis - r.fromMillis)
    }

    @Test
    fun todayAt_menurutZonaWaktu() {
        // 2026-12-12 20:00 UTC = 2026-12-13 03:00 di Jakarta.
        val now = ZonedDateTime.of(2026, 12, 12, 20, 0, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
        assertEquals(LocalDate.of(2026, 12, 13), ReportRanges.todayAt(now, jakarta))
        assertEquals(LocalDate.of(2026, 12, 12), ReportRanges.todayAt(now, ZoneId.of("UTC")))
        assertFalse(ReportRanges.todayAt(now, jakarta) == ReportRanges.todayAt(now, ZoneId.of("UTC")))
    }
}
