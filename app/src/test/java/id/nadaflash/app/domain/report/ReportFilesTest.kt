package id.nadaflash.app.domain.report

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ReportFilesTest {

    private val zone: ZoneId = ZoneId.of("Asia/Jakarta")

    @Test
    fun satuHari() {
        val day = LocalDate.of(2026, 12, 13)
        assertEquals("Laporan_20261213.pdf", ReportFiles.fileName(ReportRange(day, day, zone), ReportFormat.PDF))
    }

    @Test
    fun rentang() {
        val range = ReportRange(LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 5), zone)
        assertEquals("Laporan_20261201-20270105.xlsx", ReportFiles.fileName(range, ReportFormat.XLSX))
    }

    @Test
    fun namaAmanDanFormat() {
        val range = ReportRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), zone)
        ReportFormat.entries.forEach { format ->
            val name = ReportFiles.fileName(range, format)
            assertTrue(Regex("[A-Za-z0-9._-]+").matches(name))
            assertTrue(name.endsWith(".${format.extension}"))
        }
        assertEquals("application/pdf", ReportFormat.PDF.mimeType)
        assertTrue(ReportFormat.XLSX.mimeType.contains("spreadsheetml"))
    }
}
