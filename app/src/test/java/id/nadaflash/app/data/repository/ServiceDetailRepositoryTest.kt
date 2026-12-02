package id.nadaflash.app.data.repository

import id.nadaflash.app.data.local.dao.ServicePhotoDao
import id.nadaflash.app.data.local.dao.ServiceWorkflowDao
import id.nadaflash.app.data.local.dao.ShopProfileDao
import id.nadaflash.app.data.local.entity.ServiceLogEntity
import id.nadaflash.app.data.local.entity.ServiceOrderEntity
import id.nadaflash.app.data.local.entity.ServicePhotoEntity
import id.nadaflash.app.data.local.entity.ShopProfileEntity
import id.nadaflash.app.domain.model.BillingInput
import id.nadaflash.app.domain.model.ServiceLogType
import id.nadaflash.app.domain.model.ServiceStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceDetailRepositoryTest {

    private val workflowDao = FakeServiceWorkflowDao()
    private val photoDao = FakeServicePhotoDao()
    private val shopDao = FakeShopProfileDao()
    private val repository = ServiceDetailRepository(workflowDao, photoDao, shopDao)

    private val t0 = 1_000_000L
    private val t1 = t0 + 60_000L
    private val billing = BillingInput(laborCost = 150_000, discount = 0, warrantyDays = 14)

    private fun seedOrder(status: ServiceStatus = ServiceStatus.RECEIVED): Long {
        workflowDao.orders[1L] = ServiceOrderEntity(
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
        return 1L
    }

    // --- Ganti status ---

    @Test
    fun gantiStatus_mengubahServiceDanMencatatRiwayatBersamaan() = runBlocking {
        val id = seedOrder()

        val updated = repository.changeStatus(id, ServiceStatus.DIAGNOSING, "  Cek mainboard  ", now = t1)

        assertEquals(ServiceStatus.DIAGNOSING, updated.status)
        assertEquals(ServiceStatus.DIAGNOSING, workflowDao.orders.getValue(id).status)
        val log = workflowDao.logs.single()
        assertEquals(ServiceLogType.STATUS_CHANGE, log.type)
        assertEquals(ServiceStatus.DIAGNOSING, log.status)
        assertEquals("Cek mainboard", log.note)
        assertEquals(t1, log.createdAt)
        assertEquals(id, log.serviceOrderId)
    }

    @Test
    fun gantiStatus_catatanKosongMenjadiNull() = runBlocking {
        val id = seedOrder()

        repository.changeStatus(id, ServiceStatus.DIAGNOSING, "   ", now = t1)

        assertNull(workflowDao.logs.single().note)
    }

    @Test
    fun selesaiDenganBiaya_tersimpanBersamaStatus() = runBlocking {
        val id = seedOrder(ServiceStatus.IN_PROGRESS)

        repository.changeStatus(id, ServiceStatus.DONE, billing = billing, now = t1)

        val order = workflowDao.orders.getValue(id)
        assertEquals(150_000L, order.laborCost)
        assertEquals(14, order.warrantyDays)
        assertEquals(t1, order.completedAt)
    }

    @Test
    fun gantiStatusGagal_tidakMeninggalkanRiwayatAtauPerubahan() {
        val id = seedOrder(ServiceStatus.RECEIVED)

        // Status sama -> ditolak sebelum apa pun ditulis.
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.changeStatus(id, ServiceStatus.RECEIVED, "x", now = t1) }
        }
        // Biaya tidak valid -> ditolak sebelum apa pun ditulis.
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                repository.changeStatus(id, ServiceStatus.DONE, billing = billing.copy(laborCost = -5), now = t1)
            }
        }

        assertTrue(workflowDao.logs.isEmpty())
        assertEquals(ServiceStatus.RECEIVED, workflowDao.orders.getValue(id).status)
        assertEquals(t0, workflowDao.orders.getValue(id).updatedAt)
    }

    @Test
    fun serviceTidakAda_ditolak() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.changeStatus(99, ServiceStatus.DONE, now = t1) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.addNote(99, "halo", now = t1) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.updateBilling(99, billing, now = t1) }
        }
    }

    // --- Catatan ---

    @Test
    fun catatan_dicatatDenganStatusYangSedangBerjalan() = runBlocking {
        val id = seedOrder(ServiceStatus.IN_PROGRESS)

        repository.addNote(id, "  Ganti LCD, tunggu lem kering ", now = t1)

        val log = workflowDao.logs.single()
        assertEquals(ServiceLogType.NOTE, log.type)
        assertEquals(ServiceStatus.IN_PROGRESS, log.status)
        assertEquals("Ganti LCD, tunggu lem kering", log.note)
        // Status tidak berubah, hanya waktu ubah.
        val order = workflowDao.orders.getValue(id)
        assertEquals(ServiceStatus.IN_PROGRESS, order.status)
        assertEquals(t1, order.updatedAt)
    }

    @Test
    fun catatanKosong_ditolak() {
        val id = seedOrder()

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.addNote(id, "   ", now = t1) }
        }

        assertTrue(workflowDao.logs.isEmpty())
    }

    // --- Biaya ---

    @Test
    fun ubahBiaya_tidakMengubahStatusDanTidakMembuatRiwayat() = runBlocking {
        val id = seedOrder(ServiceStatus.IN_PROGRESS)

        repository.updateBilling(id, billing, now = t1)

        val order = workflowDao.orders.getValue(id)
        assertEquals(ServiceStatus.IN_PROGRESS, order.status)
        assertEquals(150_000L, order.laborCost)
        assertTrue(workflowDao.logs.isEmpty())
    }

    // --- Foto ---

    @Test
    fun foto_dicatatDenganPathRelatif() = runBlocking {
        val id = seedOrder()

        val photoId = repository.addPhoto(id, "photos/SRV-20261201-001_1.jpg", now = t1)

        val photo = photoDao.photos.single()
        assertEquals(photoId, photo.id)
        assertEquals(id, photo.serviceOrderId)
        assertEquals("photos/SRV-20261201-001_1.jpg", photo.filePath)
        assertEquals(t1, photo.createdAt)
    }

    @Test
    fun fotoTanpaPath_ditolak() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.addPhoto(1, "  ") }
        }
        assertTrue(photoDao.photos.isEmpty())
    }

    @Test
    fun hapusFoto_menghapusBarisnya() = runBlocking {
        val id = seedOrder()
        repository.addPhoto(id, "photos/a.jpg", now = t1)
        repository.addPhoto(id, "photos/b.jpg", now = t1)

        repository.deletePhoto(photoDao.photos.first())

        assertEquals(listOf("photos/b.jpg"), photoDao.photos.map { it.filePath })
    }

    // --- Profil toko ---

    @Test
    fun profilTokoBelumAda_memakaiNilaiBawaan() = runBlocking {
        assertEquals(ShopProfileEntity().name, repository.shopName())
        assertEquals(ShopProfileEntity().defaultWarrantyDays, repository.defaultWarrantyDays())
    }

    @Test
    fun profilTokoTersimpan_dipakai() = runBlocking {
        shopDao.profile = ShopProfileEntity(name = "Nada Flash Cell", defaultWarrantyDays = 30)

        assertEquals("Nada Flash Cell", repository.shopName())
        assertEquals(30, repository.defaultWarrantyDays())
    }
}

/** Turunan palsu: hanya akses data yang diganti; logika transaksi adalah kode asli kelas induk. */
private class FakeServiceWorkflowDao : ServiceWorkflowDao() {
    val orders = mutableMapOf<Long, ServiceOrderEntity>()
    val logs = mutableListOf<ServiceLogEntity>()

    override suspend fun getOrder(id: Long): ServiceOrderEntity? = orders[id]

    override suspend fun updateOrder(order: ServiceOrderEntity) {
        orders[order.id] = order
    }

    override suspend fun insertLog(log: ServiceLogEntity): Long {
        logs += log
        return logs.size.toLong()
    }
}

private class FakeServicePhotoDao : ServicePhotoDao {
    val photos = mutableListOf<ServicePhotoEntity>()
    private var nextId = 1L

    override suspend fun insert(photo: ServicePhotoEntity): Long {
        val id = nextId++
        photos += photo.copy(id = id)
        return id
    }

    override suspend fun delete(photo: ServicePhotoEntity) {
        photos.removeAll { it.id == photo.id }
    }

    override fun observeByOrder(orderId: Long): Flow<List<ServicePhotoEntity>> =
        flowOf(photos.filter { it.serviceOrderId == orderId })

    override suspend fun getByOrder(orderId: Long): List<ServicePhotoEntity> =
        photos.filter { it.serviceOrderId == orderId }
}

private class FakeShopProfileDao : ShopProfileDao {
    var profile: ShopProfileEntity? = null

    override fun observe(): Flow<ShopProfileEntity?> = flowOf(profile)

    override suspend fun get(): ShopProfileEntity? = profile

    override suspend fun save(profile: ShopProfileEntity) {
        this.profile = profile
    }
}
