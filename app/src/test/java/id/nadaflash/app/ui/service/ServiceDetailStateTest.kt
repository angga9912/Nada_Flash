package id.nadaflash.app.ui.service

import id.nadaflash.app.data.local.entity.CustomerEntity
import id.nadaflash.app.data.local.entity.PaymentEntity
import id.nadaflash.app.data.local.entity.ServiceOrderEntity
import id.nadaflash.app.data.local.relation.ServiceOrderDetail
import id.nadaflash.app.domain.model.BillingInput
import id.nadaflash.app.domain.model.PaymentMethod
import id.nadaflash.app.domain.model.PaymentType
import id.nadaflash.app.domain.model.ServiceStatus
import id.nadaflash.app.ui.common.formatRupiah
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceDetailStateTest {

    private fun order(block: (ServiceOrderEntity) -> ServiceOrderEntity = { it }) = block(
        ServiceOrderEntity(
            id = 1,
            serviceNumber = "SRV-20261201-001",
            customerId = 1,
            brand = "Samsung",
            model = "Galaxy A15",
            complaint = "Mati total",
            estimatedCost = 300_000
        )
    )

    // --- BillingForm.initial ---

    @Test
    fun isianAwal_pertamaKaliMemakaiEstimasiDanGaransiBawaanToko() {
        val form = BillingForm.initial(order(), defaultWarrantyDays = 7)

        assertEquals("300000", form.laborCost)
        assertEquals("", form.discount)
        assertEquals("7", form.warrantyDays)
    }

    @Test
    fun isianAwal_tanpaEstimasiKosong() {
        val form = BillingForm.initial(order { it.copy(estimatedCost = 0) }, defaultWarrantyDays = 7)

        assertEquals("", form.laborCost)
    }

    @Test
    fun isianAwal_sesudahDiselesaikanMemakaiNilaiTersimpan() {
        val done = order {
            it.copy(
                completedAt = 5L,
                laborCost = 250_000,
                discount = 20_000,
                warrantyDays = 0 // pemilik sengaja memilih tanpa garansi
            )
        }

        val form = BillingForm.initial(done, defaultWarrantyDays = 7)

        assertEquals("250000", form.laborCost)
        assertEquals("20000", form.discount)
        assertEquals("0", form.warrantyDays)
    }

    // --- BillingForm.toInput ---

    @Test
    fun toInput_isianBenar() {
        val input = BillingForm("250000", "20000", "14").toInput()

        assertEquals(BillingInput(250_000, 20_000, 14), input)
    }

    @Test
    fun toInput_kolomKosongDianggapNol() {
        assertEquals(BillingInput(0, 0, 0), BillingForm("", "", "").toInput())
    }

    @Test
    fun toInput_garansiTerlaluLamaAtauBukanAngkaDitolak() {
        assertNull(BillingForm("100", "0", "3651").toInput())
        assertNull(BillingForm("100", "0", "abc").toInput())
        assertEquals(3650, BillingForm("100", "0", "3650").toInput()?.warrantyDays)
    }

    // --- needsBillingFor ---

    @Test
    fun biayaFinalDiminta_hanyaSaatPertamaKaliSelesaiAtauDiambil() {
        val fresh = order()
        val completed = order { it.copy(completedAt = 5L) }

        assertTrue(needsBillingFor(fresh, ServiceStatus.DONE))
        assertTrue(needsBillingFor(fresh, ServiceStatus.PICKED_UP))
        assertFalse(needsBillingFor(fresh, ServiceStatus.IN_PROGRESS))
        assertFalse(needsBillingFor(fresh, ServiceStatus.CANCELLED))
        assertFalse(needsBillingFor(completed, ServiceStatus.DONE))
        assertFalse(needsBillingFor(completed, ServiceStatus.PICKED_UP))
    }

    // --- Nilai pengisi pesan WhatsApp ---

    private fun detail(order: ServiceOrderEntity, payments: List<PaymentEntity> = emptyList()) = ServiceOrderDetail(
        order = order,
        customer = CustomerEntity(id = 1, name = "Budi", phone = "081234567890"),
        photos = emptyList(),
        logs = emptyList(),
        parts = emptyList(),
        payments = payments
    )

    @Test
    fun nilaiPesan_memuatDataService() {
        val values = detail(order()).messageValues("Nada Flash.id")

        assertEquals("Budi", values["nama"])
        assertEquals("SRV-20261201-001", values["nomor_service"])
        assertEquals("Samsung Galaxy A15", values["tipe_hp"])
        assertEquals("Nada Flash.id", values["toko"])
        assertEquals(formatRupiah(300_000), values["estimasi"])
    }

    @Test
    fun nilaiPesan_totalDanSisaMengikutiBiayaDanPembayaran() {
        val paid = PaymentEntity(
            serviceOrderId = 1,
            type = PaymentType.DOWN_PAYMENT,
            method = PaymentMethod.CASH,
            amount = 100_000
        )
        val values = detail(order { it.copy(laborCost = 350_000, discount = 50_000) }, listOf(paid))
            .messageValues("Toko")

        assertEquals(formatRupiah(300_000), values["total"])
        assertEquals(formatRupiah(200_000), values["sisa"])
    }

    @Test
    fun nilaiPesan_kelebihanBayarTidakTampilMinus() {
        val overpaid = PaymentEntity(
            serviceOrderId = 1,
            type = PaymentType.SETTLEMENT,
            method = PaymentMethod.CASH,
            amount = 500_000
        )
        val values = detail(order { it.copy(laborCost = 100_000) }, listOf(overpaid)).messageValues("Toko")

        assertEquals(formatRupiah(0), values["sisa"])
    }

    @Test
    fun nilaiPesan_tanpaGaransiDitulisJelas() {
        val values = detail(order()).messageValues("Toko")

        assertEquals("tanpa garansi", values["garansi_sampai"])
    }

    @Test
    fun nilaiPesan_semuaKunciTemplateTersedia() {
        val values = detail(order()).messageValues("Toko")

        val expected = setOf("nama", "nomor_service", "tipe_hp", "estimasi", "total", "sisa", "toko", "garansi_sampai")
        assertEquals(expected, values.keys)
    }
}
