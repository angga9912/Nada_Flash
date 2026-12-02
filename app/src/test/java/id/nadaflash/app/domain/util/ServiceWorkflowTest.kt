package id.nadaflash.app.domain.util

import id.nadaflash.app.data.local.entity.ServiceOrderEntity
import id.nadaflash.app.domain.model.BillingInput
import id.nadaflash.app.domain.model.ServiceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class ServiceWorkflowTest {

    private val t0 = 1_000_000L
    private val t1 = t0 + 3_600_000L
    private val t2 = t1 + 3_600_000L
    private val day = ServiceWorkflow.DAY_MILLIS

    private fun order(
        status: ServiceStatus = ServiceStatus.RECEIVED,
        block: (ServiceOrderEntity) -> ServiceOrderEntity = { it }
    ) = block(
        ServiceOrderEntity(
            id = 1,
            serviceNumber = "SRV-20261201-001",
            customerId = 1,
            brand = "Samsung",
            model = "Galaxy A15",
            complaint = "Mati total",
            status = status,
            createdAt = t0,
            updatedAt = t0
        )
    )

    private val billing = BillingInput(laborCost = 200_000, discount = 10_000, warrantyDays = 7)

    // --- Ganti status ---

    @Test
    fun statusBiasa_hanyaMengubahStatusDanWaktuUbah() {
        val result = ServiceWorkflow.applyStatus(order(), ServiceStatus.DIAGNOSING, null, t1)

        assertEquals(ServiceStatus.DIAGNOSING, result.status)
        assertEquals(t1, result.updatedAt)
        assertNull(result.completedAt)
        assertNull(result.pickedUpAt)
        assertNull(result.warrantyEndsAt)
        assertEquals(t0, result.createdAt)
    }

    @Test
    fun statusSama_ditolak() {
        assertThrows(IllegalArgumentException::class.java) {
            ServiceWorkflow.applyStatus(order(ServiceStatus.IN_PROGRESS), ServiceStatus.IN_PROGRESS, null, t1)
        }
    }

    @Test
    fun selesai_mengisiWaktuSelesaiDanBiaya() {
        val result = ServiceWorkflow.applyStatus(order(ServiceStatus.IN_PROGRESS), ServiceStatus.DONE, billing, t1)

        assertEquals(t1, result.completedAt)
        assertEquals(200_000L, result.laborCost)
        assertEquals(10_000L, result.discount)
        assertEquals(7, result.warrantyDays)
        assertNull(result.warrantyEndsAt) // garansi baru mulai saat diambil
    }

    @Test
    fun waktuSelesaiHanyaDiisiSekali() {
        val done = ServiceWorkflow.applyStatus(order(ServiceStatus.IN_PROGRESS), ServiceStatus.DONE, null, t1)
        val reopened = ServiceWorkflow.applyStatus(done, ServiceStatus.IN_PROGRESS, null, t2)
        val doneAgain = ServiceWorkflow.applyStatus(reopened, ServiceStatus.DONE, null, t2 + 1)

        assertEquals(t1, reopened.completedAt)
        assertEquals(t1, doneAgain.completedAt)
    }

    @Test
    fun langsungDiambilTanpaSelesai_tetapMengisiWaktuSelesai() {
        val result = ServiceWorkflow.applyStatus(order(), ServiceStatus.PICKED_UP, billing, t1)

        assertEquals(t1, result.completedAt)
        assertEquals(t1, result.pickedUpAt)
    }

    // --- Garansi ---

    @Test
    fun diambil_menghitungGaransiDariWaktuDiambil() {
        val done = ServiceWorkflow.applyStatus(order(ServiceStatus.IN_PROGRESS), ServiceStatus.DONE, billing, t1)

        val result = ServiceWorkflow.applyStatus(done, ServiceStatus.PICKED_UP, null, t2)

        assertEquals(t2, result.pickedUpAt)
        assertEquals(t2 + 7 * day, result.warrantyEndsAt)
    }

    @Test
    fun tanpaGaransi_waktuBerakhirKosong() {
        val noWarranty = billing.copy(warrantyDays = 0)

        val result = ServiceWorkflow.applyStatus(order(ServiceStatus.DONE), ServiceStatus.PICKED_UP, noWarranty, t1)

        assertEquals(t1, result.pickedUpAt)
        assertNull(result.warrantyEndsAt)
    }

    @Test
    fun keluarDariDiambil_mengosongkanWaktuDiambilDanGaransi() {
        val pickedUp = ServiceWorkflow.applyStatus(order(ServiceStatus.DONE), ServiceStatus.PICKED_UP, billing, t1)

        val reopened = ServiceWorkflow.applyStatus(pickedUp, ServiceStatus.DONE, null, t2)

        assertNull(reopened.pickedUpAt)
        assertNull(reopened.warrantyEndsAt)
        assertEquals(7, reopened.warrantyDays) // lama garansi tetap, hanya jadwalnya dikosongkan
    }

    @Test
    fun diambilKembali_garansiDihitungUlangDariWaktuBaru() {
        val pickedUp = ServiceWorkflow.applyStatus(order(ServiceStatus.DONE), ServiceStatus.PICKED_UP, billing, t1)
        val reopened = ServiceWorkflow.applyStatus(pickedUp, ServiceStatus.DONE, null, t1 + 1)

        val again = ServiceWorkflow.applyStatus(reopened, ServiceStatus.PICKED_UP, null, t2)

        assertEquals(t2 + 7 * day, again.warrantyEndsAt)
    }

    @Test
    fun batal_tidakMengisiWaktuSelesaiAtauGaransi() {
        val result = ServiceWorkflow.applyStatus(order(), ServiceStatus.CANCELLED, null, t1)

        assertEquals(ServiceStatus.CANCELLED, result.status)
        assertNull(result.completedAt)
        assertNull(result.warrantyEndsAt)
    }

    // --- Ubah biaya tanpa ganti status ---

    @Test
    fun ubahBiaya_diTengahJalan_tidakMenyentuhStatusDanGaransiBelumBerlaku() {
        val result = ServiceWorkflow.applyBilling(order(ServiceStatus.IN_PROGRESS), billing, t1)

        assertEquals(ServiceStatus.IN_PROGRESS, result.status)
        assertEquals(200_000L, result.laborCost)
        assertEquals(7, result.warrantyDays)
        assertNull(result.warrantyEndsAt)
        assertEquals(t1, result.updatedAt)
    }

    @Test
    fun ubahGaransi_setelahDiambil_menghitungUlangDariWaktuDiambil() {
        val pickedUp = ServiceWorkflow.applyStatus(order(ServiceStatus.DONE), ServiceStatus.PICKED_UP, billing, t1)

        val extended = ServiceWorkflow.applyBilling(pickedUp, billing.copy(warrantyDays = 30), t2)
        val removed = ServiceWorkflow.applyBilling(pickedUp, billing.copy(warrantyDays = 0), t2)

        assertEquals(t1 + 30 * day, extended.warrantyEndsAt)
        assertNull(removed.warrantyEndsAt)
    }

    // --- Validasi biaya ---

    @Test
    fun biayaTidakValidDitolak() {
        listOf(
            billing.copy(laborCost = -1),
            billing.copy(discount = -1),
            billing.copy(warrantyDays = -1),
            billing.copy(warrantyDays = ServiceWorkflow.MAX_WARRANTY_DAYS + 1)
        ).forEach { invalid ->
            assertThrows(IllegalArgumentException::class.java) {
                ServiceWorkflow.applyBilling(order(), invalid, t1)
            }
        }
    }

    @Test
    fun batasGaransiDiterima() {
        ServiceWorkflow.validate(billing.copy(warrantyDays = 0))
        ServiceWorkflow.validate(billing.copy(warrantyDays = ServiceWorkflow.MAX_WARRANTY_DAYS))
    }
}
