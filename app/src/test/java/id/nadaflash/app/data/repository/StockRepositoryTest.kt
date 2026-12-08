package id.nadaflash.app.data.repository

import id.nadaflash.app.data.local.dao.StockDao
import id.nadaflash.app.data.local.entity.SparepartEntity
import id.nadaflash.app.data.local.entity.StockMovementEntity
import id.nadaflash.app.domain.model.SparepartInput
import id.nadaflash.app.domain.model.StockMovementType
import id.nadaflash.app.domain.util.SparepartRules
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class StockRepositoryTest {

    private val dao = FakeStockDao()
    private val repository = StockRepository(dao)

    private val t0 = 1_000_000L
    private val t1 = t0 + 60_000L

    private val lcd = SparepartInput(
        name = "LCD Samsung A12",
        category = "LCD",
        compatibility = "A12, A13",
        buyPrice = 100_000,
        sellPrice = 150_000,
        minStock = 2
    )

    private fun message(block: () -> Unit): String? =
        assertThrows(IllegalArgumentException::class.java) { block() }.message

    // --- Sparepart baru ---

    @Test
    fun baru_denganStokAwal_mencatatMutasiStokAwal() = runBlocking {
        val id = repository.create(lcd, initialStock = 5, now = t0)

        val part = dao.parts.getValue(id)
        assertEquals(5, part.stock)
        assertTrue(part.isActive)
        val movement = dao.movements.single()
        assertEquals(StockMovementType.INITIAL, movement.type)
        assertEquals(5, movement.quantityChange)
        assertEquals(100_000L, movement.unitCost)
        assertEquals(id, movement.sparepartId)
    }

    @Test
    fun baru_tanpaStokAwal_tidakAdaMutasi() = runBlocking {
        val id = repository.create(lcd, initialStock = 0, now = t0)

        assertEquals(0, dao.parts.getValue(id).stock)
        assertTrue(dao.movements.isEmpty())
    }

    @Test
    fun baru_isianDirapikan() = runBlocking {
        val id = repository.create(
            SparepartInput(name = "  Baterai A12  ", category = " Baterai ", compatibility = "   "),
            now = t0
        )

        val part = dao.parts.getValue(id)
        assertEquals("Baterai A12", part.name)
        assertEquals("Baterai", part.category)
        assertNull(part.compatibility)
    }

    @Test
    fun baru_masukanTidakValid_ditolakTanpaMenulis() {
        assertEquals(
            "Nama sparepart wajib diisi",
            message { runBlocking { repository.create(lcd.copy(name = "   "), now = t0) } }
        )
        assertEquals(
            "Harga beli tidak boleh negatif.",
            message { runBlocking { repository.create(lcd.copy(buyPrice = -1), now = t0) } }
        )
        assertEquals(
            "Stok awal tidak boleh negatif.",
            message { runBlocking { repository.create(lcd, initialStock = -3, now = t0) } }
        )

        assertTrue(dao.parts.isEmpty())
        assertTrue(dao.movements.isEmpty())
    }

    @Test
    fun baru_namaDanKategoriKembar_ditolakTanpaBedaHurufBesarKecil() = runBlocking {
        repository.create(lcd, initialStock = 1, now = t0)

        val text = message {
            runBlocking { repository.create(lcd.copy(name = "lcd samsung a12", category = "lcd"), now = t1) }
        }

        assertEquals(SparepartRules.DUPLICATE_MESSAGE, text)
        assertEquals(1, dao.parts.size)
        assertEquals(1, dao.movements.size)
    }

    @Test
    fun baru_namaSamaKategoriBeda_diizinkan() = runBlocking {
        repository.create(lcd, now = t0)

        repository.create(lcd.copy(category = "LCD Copy"), now = t1)

        assertEquals(2, dao.parts.size)
    }

    // --- Ubah data ---

    @Test
    fun ubahData_tidakMenyentuhStokDanTidakMencatatMutasi() = runBlocking {
        val id = repository.create(lcd, initialStock = 4, now = t0)
        dao.movements.clear()

        repository.updateDetails(id, lcd.copy(sellPrice = 175_000, minStock = 3), now = t1)

        val part = dao.parts.getValue(id)
        assertEquals(175_000L, part.sellPrice)
        assertEquals(3, part.minStock)
        assertEquals(4, part.stock)
        assertEquals(t1, part.updatedAt)
        assertTrue(dao.movements.isEmpty())
    }

    @Test
    fun ubahData_boleh_samaDenganDirinyaSendiri() = runBlocking {
        val id = repository.create(lcd, now = t0)

        repository.updateDetails(id, lcd.copy(sellPrice = 160_000), now = t1)

        assertEquals(160_000L, dao.parts.getValue(id).sellPrice)
    }

    @Test
    fun ubahData_menjadiKembarDenganYangLain_ditolak() = runBlocking {
        repository.create(lcd, now = t0)
        val other = repository.create(lcd.copy(category = "Lain"), now = t0)

        val text = message {
            runBlocking { repository.updateDetails(other, lcd, now = t1) }
        }

        assertEquals(SparepartRules.DUPLICATE_MESSAGE, text)
        assertEquals("Lain", dao.parts.getValue(other).category)
    }

    @Test
    fun ubahData_tidakAda_ditolak() {
        val text = message { runBlocking { repository.updateDetails(99, lcd, now = t1) } }

        assertEquals(SparepartRules.NOT_FOUND_MESSAGE, text)
    }

    // --- Barang masuk ---

    @Test
    fun restock_menambahStokDanMencatatMutasi() = runBlocking {
        val id = repository.create(lcd, initialStock = 2, now = t0)

        repository.restock(id, quantity = 10, unitCost = 100_000, supplier = "  Toko Maju  ", note = " Dus 1 ", now = t1)

        assertEquals(12, dao.parts.getValue(id).stock)
        val movement = dao.movements.last()
        assertEquals(StockMovementType.RESTOCK, movement.type)
        assertEquals(10, movement.quantityChange)
        assertEquals(100_000L, movement.unitCost)
        assertEquals("Toko Maju", movement.supplier)
        assertEquals("Dus 1", movement.note)
        assertEquals(t1, movement.createdAt)
    }

    @Test
    fun restock_hargaBeliBaru_memperbaruiHargaBeliSparepart() = runBlocking {
        val id = repository.create(lcd, initialStock = 2, now = t0)

        repository.restock(id, quantity = 5, unitCost = 120_000, now = t1)

        val part = dao.parts.getValue(id)
        assertEquals(120_000L, part.buyPrice)
        assertEquals(150_000L, part.sellPrice)
        assertEquals(7, part.stock)
    }

    @Test
    fun restock_tanpaHargaBeli_hargaSparepartTetap() = runBlocking {
        val id = repository.create(lcd, initialStock = 2, now = t0)

        repository.restock(id, quantity = 5, unitCost = null, supplier = "  ", note = "", now = t1)

        val part = dao.parts.getValue(id)
        assertEquals(100_000L, part.buyPrice)
        val movement = dao.movements.last()
        assertNull(movement.unitCost)
        assertNull(movement.supplier)
        assertNull(movement.note)
    }

    @Test
    fun restock_hargaNol_dianggapTidakDiisi() = runBlocking {
        val id = repository.create(lcd, initialStock = 2, now = t0)

        repository.restock(id, quantity = 1, unitCost = 0, now = t1)

        assertEquals(100_000L, dao.parts.getValue(id).buyPrice)
        assertNull(dao.movements.last().unitCost)
    }

    @Test
    fun restock_jumlahNolAtauNegatif_ditolakTanpaMenulis() = runBlocking {
        val id = repository.create(lcd, initialStock = 2, now = t0)
        val mutasiAwal = dao.movements.size

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.restock(id, quantity = 0, now = t1) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.restock(id, quantity = -4, now = t1) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.restock(id, quantity = 1, unitCost = -5, now = t1) }
        }

        assertEquals(2, dao.parts.getValue(id).stock)
        assertEquals(mutasiAwal, dao.movements.size)
    }

    @Test
    fun restock_sparepartDiarsipkanAtauTidakAda_ditolak() = runBlocking {
        val id = repository.create(lcd, now = t0)
        repository.archive(id, now = t1)

        assertEquals(
            SparepartRules.ARCHIVED_MESSAGE,
            message { runBlocking { repository.restock(id, quantity = 1, now = t1) } }
        )
        assertEquals(
            SparepartRules.NOT_FOUND_MESSAGE,
            message { runBlocking { repository.restock(99, quantity = 1, now = t1) } }
        )
    }

    // --- Koreksi stok ---

    @Test
    fun koreksi_naik_mencatatSelisihPositif() = runBlocking {
        val id = repository.create(lcd, initialStock = 3, now = t0)

        val delta = repository.correctStock(id, actualStock = 5, note = " Ketemu di laci ", now = t1)

        assertEquals(2, delta)
        assertEquals(5, dao.parts.getValue(id).stock)
        val movement = dao.movements.last()
        assertEquals(StockMovementType.ADJUSTMENT, movement.type)
        assertEquals(2, movement.quantityChange)
        assertEquals("Ketemu di laci", movement.note)
    }

    @Test
    fun koreksi_turun_mencatatSelisihNegatif() = runBlocking {
        val id = repository.create(lcd, initialStock = 3, now = t0)

        val delta = repository.correctStock(id, actualStock = 0, now = t1)

        assertEquals(-3, delta)
        assertEquals(0, dao.parts.getValue(id).stock)
        assertEquals(-3, dao.movements.last().quantityChange)
    }

    @Test
    fun koreksi_sama_atauNegatif_ditolakTanpaMenulis() = runBlocking {
        val id = repository.create(lcd, initialStock = 3, now = t0)
        val mutasiAwal = dao.movements.size

        assertEquals(
            "Stok sudah sama dengan jumlah tersebut.",
            message { runBlocking { repository.correctStock(id, actualStock = 3, now = t1) } }
        )
        assertEquals(
            "Stok tidak boleh negatif.",
            message { runBlocking { repository.correctStock(id, actualStock = -1, now = t1) } }
        )

        assertEquals(3, dao.parts.getValue(id).stock)
        assertEquals(mutasiAwal, dao.movements.size)
    }

    // --- Arsip ---

    @Test
    fun arsip_menyembunyikanTanpaMenghapusRiwayat() = runBlocking {
        val id = repository.create(lcd, initialStock = 3, now = t0)

        repository.archive(id, now = t1)

        val part = dao.parts.getValue(id)
        assertFalse(part.isActive)
        assertEquals(3, part.stock)
        assertEquals(1, dao.movements.size)
    }

    @Test
    fun arsip_namaBolehDipakaiLagiOlehSparepartBaru() = runBlocking {
        val id = repository.create(lcd, now = t0)
        repository.archive(id, now = t1)

        val again = repository.create(lcd, initialStock = 1, now = t1)

        assertTrue(again != id)
        assertTrue(dao.parts.getValue(again).isActive)
    }

    @Test
    fun arsip_tidakAda_ditolak() {
        assertEquals(
            SparepartRules.NOT_FOUND_MESSAGE,
            message { runBlocking { repository.archive(99, now = t1) } }
        )
    }

    // --- Aturan emas: stok selalu sama dengan jumlah mutasi ---

    @Test
    fun stok_selaluSamaDenganJumlahSemuaMutasi() = runBlocking {
        val id = repository.create(lcd, initialStock = 4, now = t0)
        repository.restock(id, 6, 100_000, now = t0 + 1)
        repository.correctStock(id, 7, now = t0 + 2)
        repository.restock(id, 3, 90_000, now = t0 + 3)
        repository.correctStock(id, 1, now = t0 + 4)

        val total = dao.movements.filter { it.sparepartId == id }.sumOf { it.quantityChange }

        assertEquals(dao.parts.getValue(id).stock, total)
        assertEquals(1, total)
    }
}

/** DAO palsu di memori: turunan abstract class, sehingga fungsi transaksi aslinya ikut diuji. */
private class FakeStockDao : StockDao() {
    val parts = linkedMapOf<Long, SparepartEntity>()
    val movements = mutableListOf<StockMovementEntity>()
    private var nextPartId = 1L
    private var nextMovementId = 1L

    override suspend fun insertSparepart(sparepart: SparepartEntity): Long {
        val id = nextPartId++
        parts[id] = sparepart.copy(id = id)
        return id
    }

    override suspend fun updateSparepart(sparepart: SparepartEntity) {
        parts[sparepart.id] = sparepart
    }

    override suspend fun getSparepart(id: Long): SparepartEntity? = parts[id]

    override suspend fun adjustStock(id: Long, delta: Int, now: Long) {
        parts[id]?.let { parts[id] = it.copy(stock = it.stock + delta, updatedAt = now) }
    }

    override suspend fun setBuyPrice(id: Long, buyPrice: Long, now: Long) {
        parts[id]?.let { parts[id] = it.copy(buyPrice = buyPrice, updatedAt = now) }
    }

    override suspend fun archive(id: Long, now: Long) {
        parts[id]?.let { parts[id] = it.copy(isActive = false, updatedAt = now) }
    }

    override suspend fun insertMovement(movement: StockMovementEntity): Long {
        val id = nextMovementId++
        movements += movement.copy(id = id)
        return id
    }

    override suspend fun countSame(name: String, category: String, excludeId: Long): Int =
        parts.values.count {
            it.isActive &&
                it.id != excludeId &&
                it.name.equals(name, ignoreCase = true) &&
                it.category.equals(category, ignoreCase = true)
        }
}
