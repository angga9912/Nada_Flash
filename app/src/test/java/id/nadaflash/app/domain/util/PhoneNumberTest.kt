package id.nadaflash.app.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneNumberTest {

    @Test
    fun normalize_nomorLokalDenganStrip() {
        assertEquals("081234567890", PhoneNumber.normalize("0812-3456-7890"))
    }

    @Test
    fun normalize_formatInternasionalDenganPlus() {
        assertEquals("081234567890", PhoneNumber.normalize("+62 812 3456 7890"))
    }

    @Test
    fun normalize_62TanpaPlus() {
        assertEquals("081234567890", PhoneNumber.normalize("6281234567890"))
    }

    @Test
    fun normalize_tanpaNolDiAwal() {
        assertEquals("081234567890", PhoneNumber.normalize("81234567890"))
    }

    @Test
    fun normalize_62DenganNolEkstra() {
        assertEquals("08123456", PhoneNumber.normalize("+62 0812 3456"))
    }

    @Test
    fun normalize_0062() {
        assertEquals("08123456", PhoneNumber.normalize("0062 812 3456"))
    }

    @Test
    fun normalize_kosongDanBukanAngka() {
        assertEquals("", PhoneNumber.normalize(""))
        assertEquals("", PhoneNumber.normalize("abc"))
    }

    @Test
    fun toWhatsApp_mengubahNolMenjadi62() {
        assertEquals("6281234567890", PhoneNumber.toWhatsApp("081234567890"))
        assertEquals("6281234567890", PhoneNumber.toWhatsApp("+62 812-3456-7890"))
        assertEquals("", PhoneNumber.toWhatsApp(""))
    }

    @Test
    fun isPhoneLike_membedakanNomorDanNama() {
        assertTrue(PhoneNumber.isPhoneLike("0812"))
        assertTrue(PhoneNumber.isPhoneLike("+62 812-34"))
        assertFalse(PhoneNumber.isPhoneLike("Budi"))
        assertFalse(PhoneNumber.isPhoneLike("Budi 2"))
        assertFalse(PhoneNumber.isPhoneLike(""))
    }

    @Test
    fun searchKey_namaBercampurAngkaTidakKehilanganHuruf() {
        assertEquals("Budi 2", PhoneNumber.searchKey("Budi 2"))
    }

    @Test
    fun searchKey_namaDipangkas() {
        assertEquals("budi", PhoneNumber.searchKey("  budi "))
    }

    @Test
    fun searchKey_nomorInternasionalDiubahKeLokal() {
        assertEquals("0812", PhoneNumber.searchKey("+62 812"))
        assertEquals("0812", PhoneNumber.searchKey("0062 812"))
    }

    @Test
    fun searchKey_62PendekTidakDiubah() {
        assertEquals("62", PhoneNumber.searchKey("62"))
    }
}
