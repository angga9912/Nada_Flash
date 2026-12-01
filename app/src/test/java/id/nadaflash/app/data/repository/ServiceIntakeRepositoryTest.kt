package id.nadaflash.app.data.repository

import id.nadaflash.app.data.local.dao.ServiceIntakeDao
import id.nadaflash.app.data.local.entity.NumberSequenceEntity
import id.nadaflash.app.data.local.entity.PaymentEntity
import id.nadaflash.app.data.local.entity.ServiceLogEntity
import id.nadaflash.app.data.local.entity.ServiceOrderEntity
import id.nadaflash.app.domain.model.PaymentMethod
import id.nadaflash.app.domain.model.PaymentType
import id.nadaflash.app.domain.model.ScreenLockType
import id.nadaflash.app.domain.model.ServiceLogType
import id.nadaflash.app.domain.model.ServiceStatus
import id.nadaflash.app.security.SecretCipher
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class ServiceIntakeRepositoryTest {

    private val intakeDao = FakeServiceIntakeDao()
    private val phoneDao = FakePhoneModelDao()
    private val repository = ServiceIntakeRepository(
        intakeDao = intakeDao,
        cipher = FakeSecretCipher(),
        phoneModels = PhoneModelRepository(phoneDao)
    )

    /** 1 Desember 2026 pukul 10.00 di zona waktu mesin uji, agar tanggal nomor service pasti. */
    private val today = millisOf(2026, 12, 1, 10)

    private fun millisOf(year: Int, month: Int, day: Int, hour: Int): Long =
        LocalDateTime.of(year, month, day, hour, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun input(
        customerId: Long = 1,
        brand: String = "Samsung",
        model: String = "Galaxy A15",
        complaint: String = "Layar pecah",
        block: (NewServiceInput) -> NewServiceInput = { it }
    ) = block(NewServiceInput(customerId = customerId, brand = brand, model = model, complaint = complaint))

    // --- Nomor service ---

    @Test
    fun nomorBertambahDalamHariYangSama() = runBlocking {
        val first = repository.receive(input(), today)
        val second = repository.receive(input(), today + 60_000)

        assertEquals("SRV-20261201-001", first.serviceNumber)
        assertEquals("SRV-20261201-002", second.serviceNumber)
        assertEquals(listOf(first.serviceNumber, second.serviceNumber), intakeDao.orders.map { it.serviceNumber })
    }

    @Test
    fun hariBaruMulaiDariSatuLagi() = runBlocking {
        repository.receive(input(), today)
        repository.receive(input(), today)

        val nextDay = repository.receive(input(), millisOf(2026, 12, 2, 9))

        assertEquals("SRV-20261202-001", nextDay.serviceNumber)
    }

    @Test
    fun nomorTidakDipakaiUlangWalauServiceDihapus() = runBlocking {
        repository.receive(input(), today)
        intakeDao.orders.clear() // service dihapus; penghitung harian tetap ada

        val next = repository.receive(input(), today)

        assertEquals("SRV-20261201-002", next.serviceNumber)
    }

    // --- Isi service dan riwayat ---

    @Test
    fun statusAwalDiterimaDanRiwayatPertamaTercatat() = runBlocking {
        val received = repository.receive(input(), today)

        val order = intakeDao.orders.single()
        assertEquals(received.id, order.id)
        assertEquals(ServiceStatus.RECEIVED, order.status)
        assertEquals(today, order.createdAt)

        val log = intakeDao.logs.single()
        assertEquals(received.id, log.serviceOrderId)
        assertEquals(ServiceLogType.STATUS_CHANGE, log.type)
        assertEquals(ServiceStatus.RECEIVED, log.status)
        assertEquals(today, log.createdAt)
    }

    @Test
    fun teksDirapikanDanKolomKosongMenjadiNull() = runBlocking {
        repository.receive(
            input(brand = "  Samsung ", model = " Galaxy A15  ", complaint = "  Mati total ") {
                it.copy(
                    imei = "   ",
                    accessoriesNote = "",
                    physicalCondition = "  Lecet di frame  "
                )
            },
            today
        )

        val order = intakeDao.orders.single()
        assertEquals("Samsung", order.brand)
        assertEquals("Galaxy A15", order.model)
        assertEquals("Mati total", order.complaint)
        assertNull(order.imei)
        assertNull(order.accessoriesNote)
        assertEquals("Lecet di frame", order.physicalCondition)
    }

    @Test
    fun kelengkapanEstimasiDanEtaTersimpan() = runBlocking {
        val eta = millisOf(2026, 12, 5, 23)

        repository.receive(
            input {
                it.copy(
                    imei = "356938035643809",
                    withCharger = true,
                    withSimCard = true,
                    estimatedCost = 350_000,
                    estimatedDoneAt = eta
                )
            },
            today
        )

        val order = intakeDao.orders.single()
        assertEquals("356938035643809", order.imei)
        assertTrue(order.withCharger)
        assertTrue(order.withSimCard)
        assertEquals(false, order.withMemoryCard)
        assertEquals(350_000L, order.estimatedCost)
        assertEquals(eta, order.estimatedDoneAt)
    }

    // --- DP ---

    @Test
    fun tanpaDpTidakAdaPembayaranTercatat() = runBlocking {
        repository.receive(input(), today)

        assertTrue(intakeDao.payments.isEmpty())
    }

    @Test
    fun dpTercatatSebagaiPembayaranUangMuka() = runBlocking {
        val received = repository.receive(
            input { it.copy(downPayment = 50_000, downPaymentMethod = PaymentMethod.TRANSFER) },
            today
        )

        val payment = intakeDao.payments.single()
        assertEquals(received.id, payment.serviceOrderId)
        assertEquals(PaymentType.DOWN_PAYMENT, payment.type)
        assertEquals(PaymentMethod.TRANSFER, payment.method)
        assertEquals(50_000L, payment.amount)
        assertEquals(today, payment.paidAt)
    }

    // --- Kunci layar ---

    @Test
    fun kunciLayarDisimpanTerenkripsi() = runBlocking {
        repository.receive(
            input { it.copy(screenLockType = ScreenLockType.PIN, screenLockSecret = " 1234 ") },
            today
        )

        val order = intakeDao.orders.single()
        assertEquals(ScreenLockType.PIN, order.screenLockType)
        assertEquals("enc:1234", order.screenLockSecret)
    }

    @Test
    fun rahasiaTidakDisimpanBilaJenisKunciTanpaKunci() = runBlocking {
        repository.receive(
            input { it.copy(screenLockType = ScreenLockType.NONE, screenLockSecret = "1234") },
            today
        )

        assertNull(intakeDao.orders.single().screenLockSecret)
    }

    @Test
    fun jenisKunciDipilihTapiRahasiaKosong_tidakMenyimpanApaPun() = runBlocking {
        repository.receive(
            input { it.copy(screenLockType = ScreenLockType.PATTERN, screenLockSecret = "   ") },
            today
        )

        val order = intakeDao.orders.single()
        assertEquals(ScreenLockType.PATTERN, order.screenLockType)
        assertNull(order.screenLockSecret)
    }

    // --- Validasi ---

    @Test
    fun pelangganWajibDipilih() {
        assertRejected(input(customerId = 0))
    }

    @Test
    fun merekWajibDiisi() {
        assertRejected(input(brand = "  "))
    }

    @Test
    fun tipeWajibDiisi() {
        assertRejected(input(model = ""))
    }

    @Test
    fun keluhanWajibDiisi() {
        assertRejected(input(complaint = " "))
    }

    @Test
    fun estimasiNegatifDitolak() {
        assertRejected(input { it.copy(estimatedCost = -1) })
    }

    @Test
    fun dpNegatifDitolak() {
        assertRejected(input { it.copy(downPayment = -1) })
    }

    private fun assertRejected(input: NewServiceInput) {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.receive(input, today) }
        }
        // Penolakan terjadi sebelum apa pun disimpan: tidak ada nomor terpakai, service, atau DP.
        assertTrue(intakeDao.orders.isEmpty())
        assertTrue(intakeDao.logs.isEmpty())
        assertTrue(intakeDao.payments.isEmpty())
        assertTrue(intakeDao.sequences.isEmpty())
    }

    // --- Kamus tipe HP ---

    @Test
    fun merekDanTipeDicatatSebagaiPemakaian() = runBlocking {
        repository.receive(input(), today)
        repository.receive(input(), today)

        val row = phoneDao.rows.single()
        assertEquals("Samsung", row.brand)
        assertEquals("Galaxy A15", row.model)
        assertEquals(2, row.usageCount)
    }

    @Test
    fun gagalMencatatTipeTidakMembatalkanService() = runBlocking {
        phoneDao.failOnInsert = true

        val received = repository.receive(input(), today)

        assertEquals("SRV-20261201-001", received.serviceNumber)
        assertEquals(1, intakeDao.orders.size)
    }
}

/**
 * DAO penerimaan palsu di memori. Hanya fungsi abstrak yang diganti; logika [receive]
 * (urutan nomor, riwayat, DP) adalah kode asli dari kelas induknya.
 */
private class FakeServiceIntakeDao : ServiceIntakeDao() {
    val sequences = mutableMapOf<String, Int>()
    val orders = mutableListOf<ServiceOrderEntity>()
    val logs = mutableListOf<ServiceLogEntity>()
    val payments = mutableListOf<PaymentEntity>()
    private var nextOrderId = 1L

    override suspend fun getLastValue(prefix: String): Int? = sequences[prefix]

    override suspend fun upsertSequence(sequence: NumberSequenceEntity) {
        sequences[sequence.prefix] = sequence.lastValue
    }

    override suspend fun insertOrder(order: ServiceOrderEntity): Long {
        val id = nextOrderId++
        orders += order.copy(id = id)
        return id
    }

    override suspend fun insertLog(log: ServiceLogEntity): Long {
        logs += log
        return logs.size.toLong()
    }

    override suspend fun insertPayment(payment: PaymentEntity): Long {
        payments += payment
        return payments.size.toLong()
    }
}

/** Penyandi palsu yang mudah dibaca di assert: "1234" -> "enc:1234". */
private class FakeSecretCipher : SecretCipher {
    override fun encrypt(plainText: String): String = "enc:$plainText"
    override fun decrypt(encoded: String): String? = encoded.removePrefix("enc:")
}
