package id.nadaflash.app.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsAppLinkTest {

    @Test
    fun nomorLokalDiubahKeFormatInternasional() {
        assertEquals("https://wa.me/6281234567890", WhatsAppLink.build("0812-3456-7890"))
        assertEquals("https://wa.me/6281234567890", WhatsAppLink.build("+62 812 3456 7890"))
    }

    @Test
    fun nomorKosongAtauBukanAngka_null() {
        assertNull(WhatsAppLink.build(""))
        assertNull(WhatsAppLink.build("   "))
        assertNull(WhatsAppLink.build("tidak ada"))
        assertNull(WhatsAppLink.build("", "pesan"))
    }

    @Test
    fun pesanKosong_tautanKeChatSaja() {
        assertEquals("https://wa.me/6281234567890", WhatsAppLink.build("081234567890", null))
        assertEquals("https://wa.me/6281234567890", WhatsAppLink.build("081234567890", "   "))
    }

    @Test
    fun spasiDiubahKePersen20BukanPlus() {
        val link = WhatsAppLink.build("081234567890", "Halo Budi")

        assertEquals("https://wa.me/6281234567890?text=Halo%20Budi", link)
        assertFalse(link!!.contains("+"))
    }

    @Test
    fun karakterKhususDiloloskan() {
        val link = WhatsAppLink.build("081234567890", "A&B=C?\nBaris 2 + sisa")!!
        val query = link.substringAfter("?text=")

        assertTrue(query.contains("%26"))   // &
        assertTrue(query.contains("%3D"))   // =
        assertTrue(query.contains("%3F"))   // ?
        assertTrue(query.contains("%0A"))   // baris baru
        assertTrue(query.contains("%2B"))   // plus asli tetap plus, bukan spasi
        assertFalse(query.contains(" "))
        assertFalse(query.contains("\n"))
    }

    @Test
    fun hurufBerakse_diloloskanSebagaiUtf8() {
        val link = WhatsAppLink.build("081234567890", "Café")!!

        assertEquals("https://wa.me/6281234567890?text=Caf%C3%A9", link)
    }
}
