package id.nadaflash.app.data.repository

import id.nadaflash.app.data.local.dao.ServicePartWorkflowDao
import id.nadaflash.app.data.local.entity.ServiceOrderEntity
import id.nadaflash.app.data.local.entity.ServicePartEntity
import id.nadaflash.app.data.local.entity.SparepartEntity
import id.nadaflash.app.data.local.entity.StockMovementEntity
import id.nadaflash.app.domain.model.ServiceStatus
import id.nadaflash.app.domain.model.StockMovementType
import id.nadaflash.app.domain.util.ServicePartRules
import id.nadaflash.app.domain.util.SparepartRules
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ServicePartRepositoryTest {

    private val dao = FakeServicePartWorkflowDao()
    private val repository = ServicePartRepository(dao)

    private val t0 = 1_000_000L
    private val t1 = t0 + 60_000L
    private val t2 = t1 + 60_000L

    private val orderId = 1L
    private val lcdId = 10L

    init {
        dao.orders[orderId] = order(orderId, ServiceStatus.IN_PROGRESS)
        dao.seedSparepart(lcdId, name = "LCD A12", stock = 5, buyPrice = 100_000, sellPrice = 150_000)
    }

    private fun order(id: Long, status: ServiceStatus) = ServiceOrderEntity(
        id = id,
        serviceNumber = "SRV-20261210-00$id",
        customerId = 1,
        brand = "Samsung",
        model = "A12",
        complaint = "Layar pecah",
        status = status,
        createdAt = t0,
        updatedAt = t0
    )

    private fun message(block: () -> Unit): String? =
        assertThrows(IllegalArgumentException::class.java) { block() }.message

    private fun stockOf(id: Long) = dao.spareparts.getValue(id).stock

    /** Stok harus selalu sama dengan jumlah semua mutasinya. */
    private fun assertStockMatchesMovements(id: Long) {
        assertEquals(dao.movements.filter { it.sparepartId == id }.sumOf { it.quantityChange }, stockOf(id))
    }

    // --- Pasang dari stok ---

    @Test
    fun pasangDariStok_mengurangiStokDanMencatatMutasi() = runBlocking {
        val partId = repository.addFromStock(orderId, lcdId, quantity = 2, now = t1)

        val part = dao.parts.getValue(partId)
        assertEquals(lcdId, part.sparepartId)
        assertEquals("LCD A12", part.name)
        assertEquals(2, part.quantity)
        assertEquals(100_000L, part.buyPrice)
        assertEquals(150_000L, part.sellPrice)
        assertEquals(3, stockOf(lcdId))

        val movement = dao.movements.last()
        assertEquals(StockMovementType.USED_IN_SERVICE, movement.type)
        assertEquals(-2, movement.quantityChange)
        assertEquals(orderId, movement.serviceOrderId)
        assertEquals("Service SRV-20261210-001", movement.note)
        assertEquals(t1, dao.orders.getValue(orderId).updatedAt)
        assertStockMatchesMovements(lcdId)
    }

    @Test
    fun pasangDariStok_hargaJualBisaDiganti_hargaBeliTetapSnapshot() = runBlocking {
        val partId = repository.addFromStock(orderId, lcdId, quantity = 1, sellPrice = 175_000, now = t1)

        val part = dao.parts.getValue(partId)
        assertEquals(175_000L, part.sellPrice)
        assertEquals(100_000L, part.buyPrice)
        // Master tidak berubah.
        assertEquals(150_000L, dao.spareparts.getValue(lcdId).sellPrice)
    }

    @Test
    fun pasangDariStok_snapshotTidakIkutBerubahBilaMasterBerubah() = runBlocking {
        val partId = repository.addFromStock(orderId, lcdId, quantity = 1, now = t1)

        dao.spareparts[lcdId] = dao.spareparts.getValue(lcdId).copy(buyPrice = 999_000, sellPrice = 1_200_000)

        val part = dao.parts.getValue(partId)
        assertEquals(100_000L, part.buyPrice)
        assertEquals(150_000L, part.sellPrice)
    }

    @Test
    fun pasangDariStok_tepatSisaStok_diizinkan() = runBlocking {
        repository.addFromStock(orderId, lcdId, quantity = 5, now = t1)

        assertEquals(0, stockOf(lcdId))
        assertStockMatchesMovements(lcdId)
    }

    @Test
    fun pasangDariStok_melebihiStok_ditolakTanpaMenulisApaPun() = runBlocking {
        val text = message { runBlocking { repository.addFromStock(orderId, lcdId, quantity = 6, now = t1) } }

        assertEquals(ServicePartRules.stockShortMessage("LCD A12", 5), text)
        assertEquals(5, stockOf(lcdId))
        assertTrue(dao.parts.isEmpty())
        assertEquals(1, dao.movements.size) // hanya mutasi stok awal
        assertEquals(t0, dao.orders.getValue(orderId).updatedAt)
    }

    @Test
    fun pasangDariStok_jumlahTidakValid_ditolak() {
        val expected = "Jumlah harus 1 sampai ${ServicePartRules.MAX_QUANTITY}."
        assertEquals(expected, message { runBlocking { repository.addFromStock(orderId, lcdId, 0, now = t1) } })
        assertEquals(expected, message { runBlocking { repository.addFromStock(orderId, lcdId, -1, now = t1) } })
        assertTrue(dao.parts.isEmpty())
    }

    @Test
    fun pasangDariStok_hargaJualNegatif_ditolak() {
        assertEquals(
            "Harga jual tidak boleh negatif.",
            message { runBlocking { repository.addFromStock(orderId, lcdId, 1, sellPrice = -1, now = t1) } }
        )
        assertEquals(5, stockOf(lcdId))
    }

    @Test
    fun pasangDariStok_sparepartTidakAda_ditolak() {
        assertEquals(
            SparepartRules.NOT_FOUND_MESSAGE,
            message { runBlocking { repository.addFromStock(orderId, 999, 1, now = t1) } }
        )
    }

    @Test
    fun pasangDariStok_sparepartDiarsipkan_ditolak() {
        dao.spareparts[lcdId] = dao.spareparts.getValue(lcdId).copy(isActive = false)

        assertEquals(
            SparepartRules.ARCHIVED_MESSAGE,
            message { runBlocking { repository.addFromStock(orderId, lcdId, 1, now = t1) } }
        )
        assertEquals(5, stockOf(lcdId))
    }

    @Test
    fun pasangDariStok_serviceTidakAda_ditolak() {
        assertEquals(
            ServicePartRules.ORDER_NOT_FOUND_MESSAGE,
            message { runBlocking { repository.addFromStock(404, lcdId, 1, now = t1) } }
        )
    }

    @Test
    fun pasangDariStok_statusFinal_ditolakTanpaMenyentuhStok() {
        listOf(ServiceStatus.PICKED_UP, ServiceStatus.CANCELLED).forEach { status ->
            dao.orders[orderId] = order(orderId, status)

            val text = message { runBlocking { repository.addFromStock(orderId, lcdId, 1, now = t1) } }

            assertTrue(text, text!!.contains(status.label))
            assertEquals(5, stockOf(lcdId))
            assertTrue(dao.parts.isEmpty())
        }
    }

    @Test
    fun pasangDariStok_statusSelesaiMasihBoleh() = runBlocking {
        dao.orders[orderId] = order(orderId, ServiceStatus.DONE)

        repository.addFromStock(orderId, lcdId, 1, now = t1)

        assertEquals(4, stockOf(lcdId))
    }

    // --- Beli luar ---

    @Test
    fun beliLuar_tidakMenyentuhStok() = runBlocking {
        val partId = repository.addExternal(orderId, "  Kaca depan  ", 1, buyPrice = 30_000, sellPrice = 60_000, now = t1)

        val part = dao.parts.getValue(partId)
        assertNull(part.sparepartId)
        assertEquals("Kaca depan", part.name)
        assertEquals(30_000L, part.buyPrice)
        assertEquals(60_000L, part.sellPrice)
        assertEquals(5, stockOf(lcdId))
        assertEquals(1, dao.movements.size)
        assertEquals(t1, dao.orders.getValue(orderId).updatedAt)
    }

    @Test
    fun beliLuar_masukanTidakValid_ditolak() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.addExternal(orderId, "   ", 1, 0, 0, now = t1) }
        }
        assertEquals(
            "Harga beli tidak boleh negatif.",
            message { runBlocking { repository.addExternal(orderId, "Kaca", 1, -1, 0, now = t1) } }
        )
        assertEquals(
            "Jumlah harus 1 sampai ${ServicePartRules.MAX_QUANTITY}.",
            message { runBlocking { repository.addExternal(orderId, "Kaca", 0, 0, 0, now = t1) } }
        )
        assertTrue(dao.parts.isEmpty())
    }

    @Test
    fun beliLuar_statusFinal_ditolak() {
        dao.orders[orderId] = order(orderId, ServiceStatus.PICKED_UP)

        val text = message { runBlocking { repository.addExternal(orderId, "Kaca", 1, 0, 0, now = t1) } }

        assertTrue(text, text!!.contains("Diambil"))
        assertTrue(dao.parts.isEmpty())
    }

    // --- Ubah baris ---

    @Test
    fun ubah_jumlahNaik_memotongSelisihDariStok() = runBlocking {
        val partId = repository.addFromStock(orderId, lcdId, quantity = 2, now = t1)

        repository.update(partId, quantity = 4, sellPrice = 150_000, now = t2)

        assertEquals(4, dao.parts.getValue(partId).quantity)
        assertEquals(1, stockOf(lcdId))
        val movement = dao.movements.last()
        assertEquals(StockMovementType.USED_IN_SERVICE, movement.type)
        assertEquals(-2, movement.quantityChange)
        assertStockMatchesMovements(lcdId)
    }

    @Test
    fun ubah_jumlahTurun_mengembalikanSelisihKeStok() = runBlocking {
        val partId = repository.addFromStock(orderId, lcdId, quantity = 4, now = t1)

        repository.update(partId, quantity = 1, sellPrice = 150_000, now = t2)

        assertEquals(1, dao.parts.getValue(partId).quantity)
        assertEquals(4, stockOf(lcdId))
        val movement = dao.movements.last()
        assertEquals(StockMovementType.RETURNED_FROM_SERVICE, movement.type)
        assertEquals(3, movement.quantityChange)
        assertStockMatchesMovements(lcdId)
    }

    @Test
    fun ubah_jumlahNaikMelebihiStok_ditolakDanTidakBerubah() = runBlocking {
        val partId = repository.addFromStock(orderId, lcdId, quantity = 3, now = t1) // sisa 2

        val text = message { runBlocking { repository.update(partId, quantity = 6, sellPrice = 150_000, now = t2) } }

        assertEquals(ServicePartRules.stockShortMessage("LCD A12", 2), text)
        assertEquals(3, dao.parts.getValue(partId).quantity)
        assertEquals(2, stockOf(lcdId))
        assertStockMatchesMovements(lcdId)
    }

    @Test
    fun ubah_naikTepatSisaStok_diizinkan() = runBlocking {
        val partId = repository.addFromStock(orderId, lcdId, quantity = 3, now = t1) // sisa 2

        repository.update(partId, quantity = 5, sellPrice = 150_000, now = t2)

        assertEquals(0, stockOf(lcdId))
        assertStockMatchesMovements(lcdId)
    }

    @Test
    fun ubah_hanyaHarga_tidakMenggerakkanStok() = runBlocking {
        val partId = repository.addFromStock(orderId, lcdId, quantity = 2, now = t1)
        val movementsBefore = dao.movements.size

        repository.update(partId, quantity = 2, sellPrice = 200_000, now = t2)

        assertEquals(200_000L, dao.parts.getValue(partId).sellPrice)
        assertEquals(movementsBefore, dao.movements.size)
        assertEquals(3, stockOf(lcdId))
        assertEquals(t2, dao.orders.getValue(orderId).updatedAt)
    }

    @Test
    fun ubah_tanpaPerubahan_tidakMenulisApaPun() = runBlocking {
        val partId = repository.addFromStock(orderId, lcdId, quantity = 2, now = t1)
        val movementsBefore = dao.movements.size

        repository.update(partId, quantity = 2, sellPrice = 150_000, now = t2)

        assertEquals(movementsBefore, dao.movements.size)
        assertEquals(t1, dao.orders.getValue(orderId).updatedAt)
    }

    @Test
    fun ubah_beliLuar_tidakMenyentuhStok() = runBlocking {
        val partId = repository.addExternal(orderId, "Kaca", 1, 30_000, 60_000, now = t1)

        repository.update(partId, quantity = 3, sellPrice = 70_000, now = t2)

        val part = dao.parts.getValue(partId)
        assertEquals(3, part.quantity)
        assertEquals(70_000L, part.sellPrice)
        assertEquals(5, stockOf(lcdId))
        assertEquals(1, dao.movements.size)
    }

    @Test
    fun ubah_statusFinal_ditolak() = runBlocking {
        val partId = repository.addFromStock(orderId, lcdId, quantity = 1, now = t1)
        dao.orders[orderId] = order(orderId, ServiceStatus.PICKED_UP)

        val text = message { runBlocking { repository.update(partId, 2, 150_000, now = t2) } }

        assertTrue(text, text!!.contains("Diambil"))
        assertEquals(1, dao.parts.getValue(partId).quantity)
        assertEquals(4, stockOf(lcdId))
    }

    @Test
    fun ubah_barisTidakAda_ditolak() {
        assertEquals(
            ServicePartRules.NOT_FOUND_MESSAGE,
            message { runBlocking { repository.update(404, 1, 0, now = t1) } }
        )
    }

    // --- Lepas baris ---

    @Test
    fun lepas_dariStok_mengembalikanStokDenganMutasi() = runBlocking {
        val partId = repository.addFromStock(orderId, lcdId, quantity = 3, now = t1)

        repository.remove(partId, now = t2)

        assertTrue(dao.parts.isEmpty())
        assertEquals(5, stockOf(lcdId))
        val movement = dao.movements.last()
        assertEquals(StockMovementType.RETURNED_FROM_SERVICE, movement.type)
        assertEquals(3, movement.quantityChange)
        assertEquals(orderId, movement.serviceOrderId)
        assertEquals(t2, dao.orders.getValue(orderId).updatedAt)
        assertStockMatchesMovements(lcdId)
    }

    @Test
    fun lepas_beliLuar_tidakMenyentuhStok() = runBlocking {
        val partId = repository.addExternal(orderId, "Kaca", 1, 30_000, 60_000, now = t1)

        repository.remove(partId, now = t2)

        assertTrue(dao.parts.isEmpty())
        assertEquals(5, stockOf(lcdId))
        assertEquals(1, dao.movements.size)
    }

    @Test
    fun lepas_padaServiceDibatalkan_diizinkanAgarStokKembali() = runBlocking {
        val partId = repository.addFromStock(orderId, lcdId, quantity = 2, now = t1)
        dao.orders[orderId] = order(orderId, ServiceStatus.CANCELLED)

        repository.remove(partId, now = t2)

        assertEquals(5, stockOf(lcdId))
        assertStockMatchesMovements(lcdId)
    }

    @Test
    fun lepas_padaServiceDiambil_ditolak() = runBlocking {
        val partId = repository.addFromStock(orderId, lcdId, quantity = 2, now = t1)
        dao.orders[orderId] = order(orderId, ServiceStatus.PICKED_UP)

        val text = message { runBlocking { repository.remove(partId, now = t2) } }

        assertTrue(text, text!!.contains("Diambil"))
        assertEquals(1, dao.parts.size)
        assertEquals(3, stockOf(lcdId))
    }

    @Test
    fun lepas_barisTidakAda_ditolak() {
        assertEquals(
            ServicePartRules.NOT_FOUND_MESSAGE,
            message { runBlocking { repository.remove(404, now = t1) } }
        )
    }

    // --- Konsistensi ---

    @Test
    fun rangkaianOperasi_stokSelaluSamaDenganJumlahMutasi() = runBlocking {
        val a = repository.addFromStock(orderId, lcdId, 2, now = t1)
        val b = repository.addFromStock(orderId, lcdId, 1, now = t1)
        repository.update(a, 3, 150_000, now = t2)
        repository.update(b, 1, 160_000, now = t2)
        repository.remove(b, now = t2)
        repository.update(a, 1, 150_000, now = t2)
        repository.addExternal(orderId, "Lem", 1, 5_000, 10_000, now = t2)

        assertStockMatchesMovements(lcdId)
        assertEquals(4, stockOf(lcdId)) // 5 awal - 1 terpasang
        assertEquals(1, dao.parts.values.count { it.sparepartId == lcdId })
        assertTrue(dao.movements.all { it.quantityChange != 0 })
    }
}

private class FakeServicePartWorkflowDao : ServicePartWorkflowDao() {
    val orders = linkedMapOf<Long, ServiceOrderEntity>()
    val spareparts = linkedMapOf<Long, SparepartEntity>()
    val parts = linkedMapOf<Long, ServicePartEntity>()
    val movements = mutableListOf<StockMovementEntity>()
    private var nextPartId = 1L
    private var nextMovementId = 1L

    /** Sparepart dengan stok awal; stok awal dicatat sebagai mutasi agar stok = jumlah mutasi. */
    fun seedSparepart(id: Long, name: String, stock: Int, buyPrice: Long, sellPrice: Long) {
        spareparts[id] = SparepartEntity(
            id = id,
            name = name,
            category = "LCD",
            buyPrice = buyPrice,
            sellPrice = sellPrice,
            stock = stock,
            createdAt = 0,
            updatedAt = 0
        )
        movements += StockMovementEntity(
            id = nextMovementId++,
            sparepartId = id,
            type = StockMovementType.INITIAL,
            quantityChange = stock,
            createdAt = 0
        )
    }

    override suspend fun getOrder(id: Long): ServiceOrderEntity? = orders[id]

    override suspend fun touchOrder(id: Long, now: Long) {
        orders[id]?.let { orders[id] = it.copy(updatedAt = now) }
    }

    override suspend fun getSparepart(id: Long): SparepartEntity? = spareparts[id]

    override suspend fun adjustStock(id: Long, delta: Int, now: Long) {
        spareparts[id]?.let { spareparts[id] = it.copy(stock = it.stock + delta, updatedAt = now) }
    }

    override suspend fun insertMovement(movement: StockMovementEntity): Long {
        val id = nextMovementId++
        movements += movement.copy(id = id)
        return id
    }

    override suspend fun getPart(id: Long): ServicePartEntity? = parts[id]

    override suspend fun insertPart(part: ServicePartEntity): Long {
        val id = nextPartId++
        parts[id] = part.copy(id = id)
        return id
    }

    override suspend fun updatePart(part: ServicePartEntity) {
        parts[part.id] = part
    }

    override suspend fun deletePart(part: ServicePartEntity) {
        parts.remove(part.id)
    }
}
