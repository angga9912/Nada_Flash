package id.nadaflash.app.data.crash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CrashReporterTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun reporter() = CrashReporter(File(tmp.root, "crash/last_crash.txt"))

    @Test
    fun belumAdaLaporan_bacaMengembalikanNull() {
        assertNull(reporter().read())
    }

    @Test
    fun tulisLaluBaca_isiSama() {
        val reporter = reporter()

        reporter.write("laporan satu")

        assertEquals("laporan satu", reporter.read())
    }

    @Test
    fun laporanBaruMenimpaYangLama() {
        val reporter = reporter()

        reporter.write("lama")
        reporter.write("baru")

        assertEquals("baru", reporter.read())
    }

    @Test
    fun clear_menghapusLaporan() {
        val reporter = reporter()
        reporter.write("laporan")

        reporter.clear()

        assertNull(reporter.read())
        assertFalse(File(tmp.root, "crash/last_crash.txt").exists())
    }

    @Test
    fun berkasKosong_dianggapTidakAda() {
        val reporter = reporter()
        reporter.write("   \n")

        assertNull(reporter.read())
    }
}
