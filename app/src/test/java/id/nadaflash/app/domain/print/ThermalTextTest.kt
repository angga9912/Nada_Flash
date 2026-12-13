package id.nadaflash.app.domain.print

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThermalTextTest {

    // ---------- sanitize

    @Test
    fun sanitize_membuangAksen() {
        assertEquals("Cafe Nandu", ThermalText.sanitize("Café Ñandú"))
    }

    @Test
    fun sanitize_menggantiTandaBacaKhusus() {
        assertEquals("Rp 1.000 - ok", ThermalText.sanitize("Rp 1.000 – ok"))
        assertEquals("'a' \"b\"", ThermalText.sanitize("‘a’ “b”"))
        assertEquals("2 x 3", ThermalText.sanitize("2 × 3"))
    }

    @Test
    fun sanitize_emojiMenjadiSatuTandaTanya() {
        assertEquals("HP ?", ThermalText.sanitize("HP 😀"))
    }

    @Test
    fun sanitize_tabJadiSpasiDanKarakterTakTerlihatDibuang() {
        assertEquals("a b", ThermalText.sanitize("a\tb"))
        assertEquals("ab", ThermalText.sanitize("a​b"))
        assertEquals("ab", ThermalText.sanitize("a\u0007b"))
    }

    @Test
    fun sanitize_pindahBarisDipertahankan() {
        assertEquals("a\nb", ThermalText.sanitize("a\nb"))
    }

    @Test
    fun sanitize_hasilSelaluAscii() {
        val result = ThermalText.sanitize("Şəhər ünïcödé € 中")
        assertTrue(result.all { it.code in 0x20..0x7E || it == '\n' })
    }

    // ---------- wrap

    @Test
    fun wrap_memecahPadaSpasi() {
        assertEquals(listOf("satu dua", "tiga", "empat"), ThermalText.wrap("satu dua tiga empat", 9))
    }

    @Test
    fun wrap_kataPanjangDipotong() {
        assertEquals(listOf("abcd", "efgh", "ij"), ThermalText.wrap("abcdefghij", 4))
    }

    @Test
    fun wrap_teksKosongMenjadiSatuBarisKosong() {
        assertEquals(listOf(""), ThermalText.wrap("", 5))
    }

    @Test
    fun wrap_pindahBarisMenjadiParagrafBaru() {
        assertEquals(listOf("a", "", "b"), ThermalText.wrap("a\n\nb", 5))
    }

    @Test
    fun wrap_tidakAdaBarisMelebihiLebar() {
        val text = "Layar pecah dan sentuhan tidak berfungsi sama sekali setelah terjatuh " +
            "dari ketinggian sekitar satu meter ke lantai keramik"
        val lines = ThermalText.wrap(text, 32)
        assertTrue(lines.size > 1)
        assertTrue(lines.all { it.length <= 32 })
    }

    // ---------- center dan rule

    @Test
    fun center_menaruhDiTengah() {
        assertEquals("  ab", ThermalText.center("ab", 6))
    }

    @Test
    fun center_teksSelebarKolomDibiarkan() {
        assertEquals("abcdef", ThermalText.center("abcdef", 4))
    }

    @Test
    fun rule_sepanjangLebar() {
        assertEquals("--------", ThermalText.rule(8))
        assertEquals("====", ThermalText.rule(4, '='))
    }

    // ---------- keyValue

    @Test
    fun keyValue_muatSatuBarisRataKanan() {
        val lines = ThermalText.keyValue("Total", "Rp 10.000", 20)
        assertEquals(1, lines.size)
        assertEquals(20, lines[0].length)
        assertTrue(lines[0].startsWith("Total"))
        assertTrue(lines[0].endsWith("Rp 10.000"))
    }

    @Test
    fun keyValue_labelPanjangDipecahDanNilaiDiBarisTerakhir() {
        val lines = ThermalText.keyValue("Layar LCD Samsung A12 (1 x Rp 350.000)", "Rp 350.000", 32)
        assertEquals(2, lines.size)
        assertEquals("Layar LCD Samsung A12 (1 x Rp", lines[0])
        assertEquals(32, lines[1].length)
        assertTrue(lines[1].startsWith("350.000)"))
        assertTrue(lines[1].endsWith("Rp 350.000"))
    }

    @Test
    fun keyValue_nilaiDiBarisSendiriBilaTidakMuat() {
        val lines = ThermalText.keyValue("Layar LCD (1 x Rp 350.000)", "Rp 350.000", 32)
        assertEquals(2, lines.size)
        assertEquals("Layar LCD (1 x Rp 350.000)", lines[0])
        assertEquals(32, lines[1].length)
        assertEquals("Rp 350.000", lines[1].trim())
    }

    @Test
    fun keyValue_tanpaNilaiHanyaLabel() {
        assertEquals(listOf("Catatan"), ThermalText.keyValue("Catatan", "", 20))
    }

    @Test
    fun keyValue_tidakAdaBarisMelebihiLebar() {
        val lines = ThermalText.keyValue(
            "Penggantian konektor charger tipe C beserta flexibel sinyal",
            "Rp 1.250.000",
            32
        )
        assertTrue(lines.all { it.length <= 32 })
        assertFalse(lines.isEmpty())
    }
}
