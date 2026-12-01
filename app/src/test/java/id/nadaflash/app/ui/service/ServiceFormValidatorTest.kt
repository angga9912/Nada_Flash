package id.nadaflash.app.ui.service

import id.nadaflash.app.data.local.entity.CustomerEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceFormValidatorTest {

    private val customer = CustomerEntity(id = 1, name = "Budi", phone = "081234")

    /** Form yang sudah benar semua; tiap tes merusak satu kolom saja. */
    private fun validState() = ServiceFormState(
        selectedCustomer = customer,
        brand = "Samsung",
        model = "Galaxy A15",
        complaint = "Layar pecah"
    )

    @Test
    fun formKosong_semuaKolomWajibBermasalah() {
        val errors = ServiceFormValidator.validate(ServiceFormState())

        assertNotNull(errors.customer)
        assertNotNull(errors.brand)
        assertNotNull(errors.model)
        assertNotNull(errors.complaint)
        assertNull(errors.imei)
        assertTrue(errors.hasError)
    }

    @Test
    fun formLengkap_tidakAdaKesalahan() {
        val errors = ServiceFormValidator.validate(validState())

        assertFalse(errors.hasError)
    }

    @Test
    fun pelangganBaru_wajibBernama() {
        val noName = validState().copy(selectedCustomer = null, newCustomerMode = true, newCustomerName = "  ")
        val withName = noName.copy(newCustomerName = "Siti")

        assertNotNull(ServiceFormValidator.validate(noName).customer)
        assertNull(ServiceFormValidator.validate(withName).customer)
    }

    @Test
    fun pelangganBaru_nomorHpBolehKosong() {
        val state = validState().copy(
            selectedCustomer = null,
            newCustomerMode = true,
            newCustomerName = "Siti",
            newCustomerPhone = ""
        )

        assertFalse(ServiceFormValidator.validate(state).hasError)
    }

    @Test
    fun merekTipeDanKeluhan_hanyaSpasiDianggapKosong() {
        val errors = ServiceFormValidator.validate(
            validState().copy(brand = "  ", model = " ", complaint = "   ")
        )

        assertNotNull(errors.brand)
        assertNotNull(errors.model)
        assertNotNull(errors.complaint)
        assertNull(errors.customer)
    }

    @Test
    fun imei_kosongBolehDiabaikan() {
        assertNull(ServiceFormValidator.validate(validState().copy(imei = "")).imei)
        assertNull(ServiceFormValidator.validate(validState().copy(imei = "   ")).imei)
    }

    @Test
    fun imei_panjangWajar14Sampai17Digit() {
        for (length in 14..17) {
            val errors = ServiceFormValidator.validate(validState().copy(imei = "1".repeat(length)))
            assertNull("panjang $length harus lolos", errors.imei)
        }
    }

    @Test
    fun imei_terlaluPendekAtauPanjangDitolak() {
        for (length in listOf(1, 13, 18)) {
            val errors = ServiceFormValidator.validate(validState().copy(imei = "1".repeat(length)))
            assertNotNull("panjang $length harus ditolak", errors.imei)
        }
    }

    @Test
    fun toMoney_mengubahDigitMenjadiAngka() {
        assertEquals(0L, "".toMoney())
        assertEquals(0L, "   ".toMoney())
        assertEquals(1_500_000L, "1500000".toMoney())
        assertEquals(500L, " 500 ".toMoney())
    }

    @Test
    fun toMoney_bukanAngkaAtauTerlaluBesarMenjadiNol() {
        assertEquals(0L, "abc".toMoney())
        assertEquals(0L, "12.5".toMoney())
        assertEquals(0L, "99999999999999999999".toMoney())
    }
}
