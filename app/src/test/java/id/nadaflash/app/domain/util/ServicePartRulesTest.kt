package id.nadaflash.app.domain.util

import id.nadaflash.app.domain.model.ServiceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ServicePartRulesTest {

    private fun message(block: () -> Unit): String? =
        assertThrows(IllegalArgumentException::class.java) { block() }.message

    @Test
    fun canAdd_hanyaSebelumStatusFinal() {
        ServiceStatus.entries.forEach { status ->
            assertEquals(!status.isFinal, ServicePartRules.canAdd(status))
        }
        assertTrue(ServicePartRules.canAdd(ServiceStatus.DONE))
        assertFalse(ServicePartRules.canAdd(ServiceStatus.PICKED_UP))
        assertFalse(ServicePartRules.canAdd(ServiceStatus.CANCELLED))
    }

    @Test
    fun canRemove_dibatalkanMasihBoleh_diambilTidak() {
        assertTrue(ServicePartRules.canRemove(ServiceStatus.IN_PROGRESS))
        assertTrue(ServicePartRules.canRemove(ServiceStatus.DONE))
        assertTrue(ServicePartRules.canRemove(ServiceStatus.CANCELLED))
        assertFalse(ServicePartRules.canRemove(ServiceStatus.PICKED_UP))
    }

    @Test
    fun requireCanAdd_pesanMenyebutStatus() {
        ServicePartRules.requireCanAdd(ServiceStatus.IN_PROGRESS)
        val text = message { ServicePartRules.requireCanAdd(ServiceStatus.PICKED_UP) }
        assertTrue(text, text!!.contains("Diambil"))
    }

    @Test
    fun requireCanRemove_pesanMenyebutStatus() {
        ServicePartRules.requireCanRemove(ServiceStatus.CANCELLED)
        val text = message { ServicePartRules.requireCanRemove(ServiceStatus.PICKED_UP) }
        assertTrue(text, text!!.contains("Diambil"))
    }

    @Test
    fun requireQuantity_satuSampaiBatas() {
        ServicePartRules.requireQuantity(1)
        ServicePartRules.requireQuantity(ServicePartRules.MAX_QUANTITY)
        val expected = "Jumlah harus 1 sampai ${ServicePartRules.MAX_QUANTITY}."
        assertEquals(expected, message { ServicePartRules.requireQuantity(0) })
        assertEquals(expected, message { ServicePartRules.requireQuantity(-2) })
        assertEquals(expected, message { ServicePartRules.requireQuantity(ServicePartRules.MAX_QUANTITY + 1) })
    }

    @Test
    fun requirePrices_tidakNegatifDanWajar() {
        ServicePartRules.requirePrices(0, 0)
        ServicePartRules.requirePrices(ServicePartRules.MAX_PRICE, ServicePartRules.MAX_PRICE)
        assertEquals("Harga beli tidak boleh negatif.", message { ServicePartRules.requirePrices(-1, 0) })
        assertEquals("Harga jual tidak boleh negatif.", message { ServicePartRules.requirePrices(0, -1) })
        assertEquals(
            "Harga terlalu besar.",
            message { ServicePartRules.requirePrices(0, ServicePartRules.MAX_PRICE + 1) }
        )
        assertEquals(
            "Harga terlalu besar.",
            message { ServicePartRules.requirePrices(ServicePartRules.MAX_PRICE + 1, 0) }
        )
    }

    @Test
    fun cleanName_dirapikanDanWajibTerisi() {
        assertEquals("Baterai A12", ServicePartRules.cleanName("  Baterai A12 "))
        assertThrows(IllegalArgumentException::class.java) { ServicePartRules.cleanName("   ") }
    }

    @Test
    fun stockShortMessage_menyebutNamaDanSisa() {
        assertEquals(
            "Stok LCD A12 tidak cukup (tersisa 1). Tambah stok dulu atau catat sebagai beli luar.",
            ServicePartRules.stockShortMessage("LCD A12", 1)
        )
    }
}
