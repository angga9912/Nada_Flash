package id.nadaflash.app.ui.stock

import id.nadaflash.app.ui.common.formatRupiah
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StockInputTest {

    // --- isian angka ---

    @Test
    fun digitsOnly_membuangSelainAngkaDanMemotong() {
        assertEquals("12345", "1a2-3 4.5,".digitsOnly(10))
        assertEquals("123", "123456".digitsOnly(3))
        assertEquals("", "abc".digitsOnly(5))
    }

    @Test
    fun toRupiah_kosongAtauTidakValid_nol() {
        assertEquals(0L, "".toRupiah())
        assertEquals(0L, "abc".toRupiah())
        assertEquals(150_000L, " 150000 ".toRupiah())
    }

    @Test
    fun toCount_kosongAtauTerlaluBesar_nol() {
        assertEquals(0, "".toCount())
        assertEquals(0, "99999999999".toCount())
        assertEquals(12, "12".toCount())
    }

    // --- tanda selisih ---

    @Test
    fun signedCount_positifDiberiTandaTambah() {
        assertEquals("+5", signedCount(5))
        assertEquals("-2", signedCount(-2))
        assertEquals("0", signedCount(0))
    }

    // --- laba ---

    @Test
    fun marginHint_labaDanPersen() {
        assertEquals(
            "Laba ${formatRupiah(50_000)} per unit (50% dari harga beli).",
            marginHint(buyPrice = 100_000, sellPrice = 150_000)
        )
    }

    @Test
    fun marginHint_persenDibulatkanKeBawah() {
        assertEquals(
            "Laba ${formatRupiah(1)} per unit (33% dari harga beli).",
            marginHint(buyPrice = 3, sellPrice = 4)
        )
    }

    @Test
    fun marginHint_hargaJualSamaDenganBeli_labaNol() {
        assertEquals(
            "Laba ${formatRupiah(0)} per unit (0% dari harga beli).",
            marginHint(buyPrice = 100_000, sellPrice = 100_000)
        )
    }

    @Test
    fun marginHint_rugi_memberiPeringatan() {
        val hint = marginHint(buyPrice = 200_000, sellPrice = 150_000)

        assertEquals("Harga jual di bawah harga beli (rugi ${formatRupiah(50_000)} per unit).", hint)
        assertTrue(hint!!.startsWith("Harga jual di bawah"))
    }

    @Test
    fun marginHint_hargaBelumLengkap_null() {
        assertNull(marginHint(buyPrice = 0, sellPrice = 150_000))
        assertNull(marginHint(buyPrice = 100_000, sellPrice = 0))
        assertNull(marginHint(buyPrice = 0, sellPrice = 0))
    }
}
