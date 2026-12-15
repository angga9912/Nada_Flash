package id.nadaflash.app.domain.crash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class CrashReportTest {

    private val environment = CrashReport.Environment(
        appVersionName = "1.0.0",
        appVersionCode = 12,
        sdkInt = 35,
        device = "Samsung SM-A155F"
    )

    private val jakarta = ZoneId.of("Asia/Jakarta")

    // 2026-12-14T09:35:10Z = 16:35:10 WIB
    private val at = 1_797_240_910_000L

    private fun report(error: Throwable, thread: String = "main") =
        CrashReport.format(error, thread, at, environment, jakarta)

    @Test
    fun memuatKeteranganUtama() {
        val text = report(IllegalStateException("rusak"))

        assertTrue(text.contains("Laporan kerusakan Nada Flash.id"))
        assertTrue(text.contains("Waktu: 2026-12-14 16:35:10"))
        assertTrue(text.contains("Versi aplikasi: 1.0.0 (12)"))
        assertTrue(text.contains("Android: API 35, Samsung SM-A155F"))
        assertTrue(text.contains("Thread: main"))
    }

    @Test
    fun memuatJenisPesanDanSebab() {
        val error = RuntimeException("luar", IllegalArgumentException("dalam"))

        val text = report(error)

        assertTrue(text.contains("java.lang.RuntimeException: luar"))
        assertTrue(text.contains("Caused by: java.lang.IllegalArgumentException: dalam"))
    }

    @Test
    fun laporanPanjangDipotongDanBerakhirDenganPenanda() {
        val error = IllegalStateException("x".repeat(CrashReport.MAX_CHARS * 2))

        val text = report(error)

        assertEquals(CrashReport.MAX_CHARS, text.length)
        assertTrue(text.endsWith("... laporan dipotong ..."))
    }

    @Test
    fun laporanPendekTidakDipotong() {
        val text = report(IllegalStateException("kecil"))

        assertTrue(text.length < CrashReport.MAX_CHARS)
        assertTrue(!text.contains("laporan dipotong"))
    }
}
