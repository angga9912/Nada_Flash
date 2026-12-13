package id.nadaflash.app.ui.report

import id.nadaflash.app.domain.report.BucketGranularity
import id.nadaflash.app.domain.report.ReportRange
import id.nadaflash.app.domain.report.ReportRanges
import id.nadaflash.app.ui.common.formatDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ReportFormatTest {

    private val jakarta: ZoneId = ZoneId.of("Asia/Jakarta")

    @Test
    fun formatRange_satuHariHanyaSatuTanggal() {
        val day = LocalDate.of(2026, 12, 13)
        val text = formatRange(ReportRange(day, day, jakarta))
        assertEquals(formatDate(ReportRange(day, day, jakarta).fromMillis, jakarta), text)
        assertTrue("–" !in text)
    }

    @Test
    fun formatRange_rentangMemuatTanggalAwalDanAkhirTermasuk() {
        val range = ReportRange(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 13), jakarta)
        val expected = "${formatDate(range.fromMillis, jakarta)} – ${formatDate(LocalDate.of(2026, 12, 13).atStartOfDay(jakarta).toInstant().toEpochMilli(), jakarta)}"
        assertEquals(expected, formatRange(range))
    }

    @Test
    fun formatBucketLabel_harianDanBulanan() {
        val day = formatBucketLabel(LocalDate.of(2026, 12, 5), BucketGranularity.DAY)
        assertTrue(day.startsWith("5 "))
        val month = formatBucketLabel(LocalDate.of(2026, 12, 1), BucketGranularity.MONTH)
        assertTrue(month.endsWith("2026"))
    }

    @Test
    fun formatMargin_koma() {
        assertEquals("60,0%", formatMargin(60.0))
        assertEquals("-50,0%", formatMargin(-50.0))
        assertEquals("33,3%", formatMargin(100.0 / 3))
        assertEquals("-", formatMargin(null))
    }

    @Test
    fun pickerMillis_bolakBalik() {
        val date = LocalDate.of(2026, 12, 13)
        val millis = ReportRanges.toPickerMillis(date)
        assertEquals(date, ReportRanges.dateFromPickerMillis(millis))
        // Tengah malam UTC; di zona Jakarta (UTC+7) tetap hari yang sama.
        assertEquals(date, ReportRanges.dateFromPickerMillis(millis + 3_600_000L))
    }
}
