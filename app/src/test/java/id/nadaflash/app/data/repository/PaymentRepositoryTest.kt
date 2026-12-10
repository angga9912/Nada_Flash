package id.nadaflash.app.data.repository

import id.nadaflash.app.data.local.dao.PaymentWorkflowDao
import id.nadaflash.app.data.local.entity.PaymentEntity
import id.nadaflash.app.data.local.entity.ServiceOrderEntity
import id.nadaflash.app.domain.model.PaymentMethod
import id.nadaflash.app.domain.model.PaymentType
import id.nadaflash.app.domain.util.PaymentRules
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentRepositoryTest {

    private val dao = FakePaymentWorkflowDao()
    private val repository = PaymentRepository(dao)

    private val t0 = 1_000_000_000L
    private val t1 = t0 + 60_000L
    private val t2 = t1 + 60_000L

    private val orderId = 1L

    init {
        dao.orders[orderId] = ServiceOrderEntity(
            id = orderId,
            serviceNumber = "SRV-20261210-001",
            customerId = 1,
            brand = "Samsung",
            model = "A12",
            complaint = "Layar pecah",
            createdAt = t0,
            updatedAt = t0
        )
    }

    private fun message(block: () -> Unit): String? =
        assertThrows(IllegalArgumentException::class.java) { block() }.message

    private fun paidNet() = dao.payments.values.sumOf { it.amount }

    // --- Catat ---

    @Test
    fun dp_disimpanPositifDenganMetodeDanWaktu() = runBlocking {
        val id = repository.record(orderId, PaymentType.DOWN_PAYMENT, PaymentMethod.CASH, 50_000, now = t1)

        val payment = dao.payments.getValue(id)
        assertEquals(PaymentType.DOWN_PAYMENT, payment.type)
        assertEquals(PaymentMethod.CASH, payment.method)
        assertEquals(50_000L, payment.amount)
        assertEquals(t1, payment.paidAt) // paidAt null = sekarang
        assertEquals(t1, dao.orders.getValue(orderId).updatedAt)
    }

    @Test
    fun tanggalBayarBisaMundur() = runBlocking {
        val earlier = t0 - 86_400_000L

        val id = repository.record(
            orderId, PaymentType.SETTLEMENT, PaymentMethod.TRANSFER, 80_000, paidAt = earlier, now = t1
        )

        assertEquals(earlier, dao.payments.getValue(id).paidAt)
    }

    @Test
    fun tanggalBayarMasaDepan_ditolak() {
        assertEquals(
            "Tanggal pembayaran tidak boleh di masa depan.",
            message {
                runBlocking {
                    repository.record(
                        orderId, PaymentType.SETTLEMENT, PaymentMethod.CASH, 1_000,
                        paidAt = t1 + 3_600_000L, now = t1
                    )
                }
            }
        )
        assertTrue(dao.payments.isEmpty())
    }

    @Test
    fun catatanDirapikan_kosongMenjadiNull() = runBlocking {
        val withNote = repository.record(
            orderId, PaymentType.DOWN_PAYMENT, PaymentMethod.QRIS, 10_000, note = "  lunas via QR  ", now = t1
        )
        val blank = repository.record(
            orderId, PaymentType.DOWN_PAYMENT, PaymentMethod.QRIS, 10_000, note = "   ", now = t1
        )

        assertEquals("lunas via QR", dao.payments.getValue(withNote).note)
        assertNull(dao.payments.getValue(blank).note)
    }

    @Test
    fun nominalTidakValid_ditolakTanpaMenulis() {
        assertEquals(
            "Nominal harus lebih dari 0.",
            message { runBlocking { repository.record(orderId, PaymentType.DOWN_PAYMENT, PaymentMethod.CASH, 0, now = t1) } }
        )
        assertEquals(
            "Nominal harus lebih dari 0.",
            message { runBlocking { repository.record(orderId, PaymentType.DOWN_PAYMENT, PaymentMethod.CASH, -5, now = t1) } }
        )
        assertEquals(
            "Nominal terlalu besar.",
            message {
                runBlocking {
                    repository.record(
                        orderId, PaymentType.DOWN_PAYMENT, PaymentMethod.CASH,
                        PaymentRules.MAX_AMOUNT + 1, now = t1
                    )
                }
            }
        )
        assertTrue(dao.payments.isEmpty())
        assertEquals(t0, dao.orders.getValue(orderId).updatedAt)
    }

    @Test
    fun serviceTidakAda_ditolak() {
        assertEquals(
            PaymentRules.ORDER_NOT_FOUND_MESSAGE,
            message { runBlocking { repository.record(404, PaymentType.DOWN_PAYMENT, PaymentMethod.CASH, 1_000, now = t1) } }
        )
    }

    // --- Pengembalian ---

    @Test
    fun pengembalian_disimpanNegatifDanMengurangiUangDiterima() = runBlocking {
        repository.record(orderId, PaymentType.DOWN_PAYMENT, PaymentMethod.CASH, 100_000, now = t1)

        val id = repository.record(orderId, PaymentType.REFUND, PaymentMethod.CASH, 30_000, now = t2)

        assertEquals(-30_000L, dao.payments.getValue(id).amount)
        assertEquals(70_000L, paidNet())
    }

    @Test
    fun pengembalian_tepatSeluruhUangDiterima_diizinkan() = runBlocking {
        repository.record(orderId, PaymentType.DOWN_PAYMENT, PaymentMethod.CASH, 100_000, now = t1)

        repository.record(orderId, PaymentType.REFUND, PaymentMethod.CASH, 100_000, now = t2)

        assertEquals(0L, paidNet())
    }

    @Test
    fun pengembalian_melebihiUangDiterima_ditolak() = runBlocking {
        repository.record(orderId, PaymentType.DOWN_PAYMENT, PaymentMethod.CASH, 100_000, now = t1)

        val text = message {
            runBlocking { repository.record(orderId, PaymentType.REFUND, PaymentMethod.CASH, 100_001, now = t2) }
        }

        assertEquals(PaymentRules.REFUND_TOO_MUCH_MESSAGE, text)
        assertEquals(100_000L, paidNet())
        assertEquals(1, dao.payments.size)
    }

    @Test
    fun pengembalian_tanpaUangDiterima_ditolak() {
        assertEquals(
            PaymentRules.REFUND_TOO_MUCH_MESSAGE,
            message { runBlocking { repository.record(orderId, PaymentType.REFUND, PaymentMethod.CASH, 1, now = t1) } }
        )
    }

    @Test
    fun pengembalianBerulang_totalTidakBolehLewatUangDiterima() = runBlocking {
        repository.record(orderId, PaymentType.DOWN_PAYMENT, PaymentMethod.CASH, 100_000, now = t1)
        repository.record(orderId, PaymentType.REFUND, PaymentMethod.CASH, 60_000, now = t1)

        assertEquals(
            PaymentRules.REFUND_TOO_MUCH_MESSAGE,
            message { runBlocking { repository.record(orderId, PaymentType.REFUND, PaymentMethod.CASH, 50_000, now = t2) } }
        )
        repository.record(orderId, PaymentType.REFUND, PaymentMethod.CASH, 40_000, now = t2)

        assertEquals(0L, paidNet())
    }

    // --- Hapus ---

    @Test
    fun hapus_pembayaranSalahCatat_hilangDariCatatan() = runBlocking {
        val id = repository.record(orderId, PaymentType.DOWN_PAYMENT, PaymentMethod.CASH, 50_000, now = t1)

        repository.remove(id, now = t2)

        assertTrue(dao.payments.isEmpty())
        assertEquals(t2, dao.orders.getValue(orderId).updatedAt)
    }

    @Test
    fun hapus_dpSaatSudahAdaPengembalian_diblokirBilaMembuatNegatif() = runBlocking {
        val dp = repository.record(orderId, PaymentType.DOWN_PAYMENT, PaymentMethod.CASH, 100_000, now = t1)
        repository.record(orderId, PaymentType.REFUND, PaymentMethod.CASH, 30_000, now = t1)

        val text = message { runBlocking { repository.remove(dp, now = t2) } }

        assertEquals(PaymentRules.DELETE_BLOCKED_MESSAGE, text)
        assertEquals(2, dao.payments.size)
        assertEquals(70_000L, paidNet())
    }

    @Test
    fun hapus_pengembalianLebihDulu_lalu_dpBolehDihapus() = runBlocking {
        val dp = repository.record(orderId, PaymentType.DOWN_PAYMENT, PaymentMethod.CASH, 100_000, now = t1)
        val refund = repository.record(orderId, PaymentType.REFUND, PaymentMethod.CASH, 30_000, now = t1)

        repository.remove(refund, now = t2)
        assertEquals(100_000L, paidNet())
        repository.remove(dp, now = t2)

        assertTrue(dao.payments.isEmpty())
    }

    @Test
    fun hapus_dpYangTidakMembuatNegatif_diizinkan() = runBlocking {
        val dp1 = repository.record(orderId, PaymentType.DOWN_PAYMENT, PaymentMethod.CASH, 50_000, now = t1)
        repository.record(orderId, PaymentType.SETTLEMENT, PaymentMethod.TRANSFER, 80_000, now = t1)
        repository.record(orderId, PaymentType.REFUND, PaymentMethod.CASH, 20_000, now = t1)

        // Net 110.000; menghapus DP 50.000 menyisakan 60.000 (>= 0).
        repository.remove(dp1, now = t2)

        assertEquals(60_000L, paidNet())
    }

    @Test
    fun hapus_pembayaranTidakAda_ditolak() {
        assertEquals(
            PaymentRules.NOT_FOUND_MESSAGE,
            message { runBlocking { repository.remove(404, now = t1) } }
        )
    }

    @Test
    fun hapus_pembayaranServiceLain_tidakTerpengaruh() = runBlocking {
        dao.orders[2L] = dao.orders.getValue(orderId).copy(id = 2, serviceNumber = "SRV-20261210-002")
        val other = repository.record(2L, PaymentType.DOWN_PAYMENT, PaymentMethod.CASH, 10_000, now = t1)
        repository.record(orderId, PaymentType.DOWN_PAYMENT, PaymentMethod.CASH, 90_000, now = t1)
        repository.record(orderId, PaymentType.REFUND, PaymentMethod.CASH, 90_000, now = t1)

        repository.remove(other, now = t2)

        assertEquals(2, dao.payments.size)
        assertEquals(0L, paidNet())
    }
}

private class FakePaymentWorkflowDao : PaymentWorkflowDao() {
    val orders = linkedMapOf<Long, ServiceOrderEntity>()
    val payments = linkedMapOf<Long, PaymentEntity>()
    private var nextId = 1L

    override suspend fun getOrder(id: Long): ServiceOrderEntity? = orders[id]

    override suspend fun touchOrder(id: Long, now: Long) {
        orders[id]?.let { orders[id] = it.copy(updatedAt = now) }
    }

    override suspend fun getTotalPaid(orderId: Long): Long =
        payments.values.filter { it.serviceOrderId == orderId }.sumOf { it.amount }

    override suspend fun getPayment(id: Long): PaymentEntity? = payments[id]

    override suspend fun insertPayment(payment: PaymentEntity): Long {
        val id = nextId++
        payments[id] = payment.copy(id = id)
        return id
    }

    override suspend fun deletePayment(payment: PaymentEntity) {
        payments.remove(payment.id)
    }
}
