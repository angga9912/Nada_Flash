package id.nadaflash.app.data.repository

import androidx.paging.PagingSource
import id.nadaflash.app.data.local.dao.CustomerDao
import id.nadaflash.app.data.local.entity.CustomerEntity
import id.nadaflash.app.data.local.relation.CustomerListItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomerRepositoryTest {

    private val dao = FakeCustomerDao()
    private val repository = CustomerRepository(dao)

    @Test
    fun create_menormalkanNamaDanNomor() = runBlocking {
        val result = repository.create("  Budi  ", "+62 812-3456-789", "  langganan ")

        assertTrue(result is CustomerSaveResult.Saved)
        val saved = dao.rows.single()
        assertEquals("Budi", saved.name)
        assertEquals("08123456789", saved.phone)
        assertEquals("langganan", saved.notes)
    }

    @Test
    fun create_nomorDanNamaSamaDitolakWalauBedaHurufBesar() = runBlocking {
        repository.create("Budi", "081234", null)

        val result = repository.create("BUDI", "+62 81234", null)

        assertTrue(result is CustomerSaveResult.Duplicate)
        assertEquals(1, dao.rows.size)
    }

    @Test
    fun create_nomorSamaTapiNamaBeda_dianggapKeluarga() = runBlocking {
        repository.create("Budi", "081234", null)

        val result = repository.create("Siti", "081234", null)

        assertTrue(result is CustomerSaveResult.Saved)
        assertEquals(2, dao.rows.size)
    }

    @Test
    fun create_tanpaNomorTidakPernahDianggapGanda() = runBlocking {
        repository.create("Budi", "", null)

        val result = repository.create("Budi", "", null)

        assertTrue(result is CustomerSaveResult.Saved)
        assertEquals(2, dao.rows.size)
    }

    @Test(expected = IllegalArgumentException::class)
    fun create_namaKosongDitolak(): Unit = runBlocking {
        repository.create("   ", "0812", null)
        Unit
    }

    @Test
    fun createOrGet_memakaiPelangganYangSudahAda() = runBlocking {
        val first = repository.createOrGet("Budi", "081234", null)

        val second = repository.createOrGet("budi", "081234", null)

        assertEquals(first, second)
        assertEquals(1, dao.rows.size)
    }

    @Test
    fun update_dirinyaSendiriBukanGanda() = runBlocking {
        val id = (repository.create("Budi", "081234", null) as CustomerSaveResult.Saved).id
        val existing = dao.rows.single { it.id == id }

        val result = repository.update(existing.copy(notes = "VIP"))

        assertTrue(result is CustomerSaveResult.Saved)
        assertEquals("VIP", dao.rows.single().notes)
    }

    @Test
    fun update_menjadiGandaPelangganLainDitolak() = runBlocking {
        repository.create("Budi", "081234", null)
        val sitiId = (repository.create("Siti", "081234", null) as CustomerSaveResult.Saved).id
        val siti = dao.rows.single { it.id == sitiId }

        val result = repository.update(siti.copy(name = "budi"))

        assertTrue(result is CustomerSaveResult.Duplicate)
        assertEquals("Siti", dao.rows.single { it.id == sitiId }.name)
    }

    @Test
    fun delete_ditolakBilaPunyaService() = runBlocking {
        val id = (repository.create("Budi", "081234", null) as CustomerSaveResult.Saved).id
        dao.serviceCount = 2

        val deleted = repository.delete(dao.rows.single { it.id == id })

        assertFalse(deleted)
        assertEquals(1, dao.rows.size)
    }

    @Test
    fun delete_berhasilBilaBelumPunyaService() = runBlocking {
        val id = (repository.create("Budi", "081234", null) as CustomerSaveResult.Saved).id

        val deleted = repository.delete(dao.rows.single { it.id == id })

        assertTrue(deleted)
        assertNull(dao.getById(id))
    }
}

/** DAO palsu di memori: cukup untuk menguji aturan bisnis repository tanpa database. */
private class FakeCustomerDao : CustomerDao {
    val rows = mutableListOf<CustomerEntity>()
    var serviceCount = 0
    private var nextId = 1L

    override suspend fun insert(customer: CustomerEntity): Long {
        val id = nextId++
        rows += customer.copy(id = id)
        return id
    }

    override suspend fun update(customer: CustomerEntity) {
        val index = rows.indexOfFirst { it.id == customer.id }
        if (index >= 0) rows[index] = customer
    }

    override suspend fun delete(customer: CustomerEntity) {
        rows.removeAll { it.id == customer.id }
    }

    override suspend fun getById(id: Long): CustomerEntity? = rows.firstOrNull { it.id == id }

    override fun observeById(id: Long): Flow<CustomerEntity?> = flowOf(rows.firstOrNull { it.id == id })

    override suspend fun countServices(customerId: Long): Int = serviceCount

    override suspend fun findByPhone(phone: String): CustomerEntity? =
        rows.firstOrNull { it.phone == phone && it.phone.isNotEmpty() }

    override suspend fun findDuplicate(phone: String, name: String, excludeId: Long): CustomerEntity? =
        rows.firstOrNull {
            phone.isNotEmpty() && it.phone == phone &&
                it.name.equals(name, ignoreCase = true) && it.id != excludeId
        }

    override fun pagingList(query: String): PagingSource<Int, CustomerListItem> =
        throw UnsupportedOperationException("tidak dipakai di unit test")

    override suspend fun search(query: String, limit: Int): List<CustomerEntity> =
        rows.filter { it.name.contains(query, ignoreCase = true) || it.phone.contains(query) }.take(limit)
}
