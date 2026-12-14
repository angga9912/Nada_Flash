package id.nadaflash.app.domain.print

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThermalPaperTest {

    @Test
    fun jumlahKolom() {
        assertEquals(32, ThermalPaper.MM_58.columns)
        assertEquals(48, ThermalPaper.MM_80.columns)
    }

    @Test
    fun hanyaKertasLebarYangDipotong() {
        assertFalse(ThermalPaper.MM_58.cutAfter)
        assertTrue(ThermalPaper.MM_80.cutAfter)
    }

    @Test
    fun fromName_mengenaliNilaiTersimpan() {
        assertEquals(ThermalPaper.MM_80, ThermalPaper.fromName("MM_80"))
        assertEquals(ThermalPaper.MM_58, ThermalPaper.fromName("MM_58"))
    }

    @Test
    fun fromName_nilaiTakDikenalKembaliKeDefault() {
        assertEquals(ThermalPaper.DEFAULT, ThermalPaper.fromName(null))
        assertEquals(ThermalPaper.DEFAULT, ThermalPaper.fromName("MM_100"))
        assertEquals(ThermalPaper.MM_58, ThermalPaper.DEFAULT)
    }

    @Test
    fun printerSettings_terpasangBilaAlamatAda() {
        assertFalse(PrinterSettings().isConfigured)
        assertFalse(PrinterSettings(address = "  ").isConfigured)
        assertTrue(PrinterSettings(address = "00:11:22:33:44:55").isConfigured)
    }

    @Test
    fun printerSettings_namaTampilanKembaliKeAlamat() {
        assertEquals("RPP02N", PrinterSettings(address = "AA", name = "RPP02N").displayName)
        assertEquals("AA", PrinterSettings(address = "AA", name = " ").displayName)
        assertEquals("", PrinterSettings().displayName)
    }
}
