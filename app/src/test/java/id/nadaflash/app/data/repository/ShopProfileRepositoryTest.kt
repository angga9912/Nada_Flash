package id.nadaflash.app.data.repository

import id.nadaflash.app.data.local.dao.ShopProfileDao
import id.nadaflash.app.data.local.entity.ShopProfileEntity
import id.nadaflash.app.domain.model.ShopProfileInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class ShopProfileRepositoryTest {

    private val dao = InMemoryShopProfileDao()
    private val repository = ShopProfileRepository(dao)

    @Test
    fun belumAdaBaris_memakaiNilaiBawaan() = runBlocking {
        assertEquals(ShopProfileEntity(), repository.get())
        assertEquals(ShopProfileEntity(), repository.observe().first())
    }

    @Test
    fun simpan_menulisKeIdTetapDenganIsianRapi() = runBlocking {
        repository.save(
            ShopProfileInput(
                name = "  Toko Nada  ",
                address = "Jl. Mawar 1",
                phone = "0812",
                receiptFooter = "Makasih",
                termsAndConditions = "1. Satu",
                defaultWarrantyDays = 30
            )
        )

        val saved = repository.get()
        assertEquals(ShopProfileEntity.SINGLETON_ID, saved.id)
        assertEquals("Toko Nada", saved.name)
        assertEquals("Jl. Mawar 1", saved.address)
        assertEquals("0812", saved.phone)
        assertEquals("Makasih", saved.receiptFooter)
        assertEquals("1. Satu", saved.termsAndConditions)
        assertEquals(30, saved.defaultWarrantyDays)
        assertEquals(saved, repository.observe().first())
    }

    @Test
    fun simpan_mempertahankanLogoYangSudahAda() = runBlocking {
        dao.row.value = ShopProfileEntity(logoPath = "logo/toko.png")

        repository.save(ShopProfileInput(name = "Baru"))

        assertEquals("logo/toko.png", repository.get().logoPath)
        assertEquals("Baru", repository.get().name)
    }

    @Test
    fun simpan_tidakValid_ditolakDanTidakMenimpa() = runBlocking {
        repository.save(ShopProfileInput(name = "Lama"))

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.save(ShopProfileInput(name = "")) }
        }

        assertEquals("Lama", repository.get().name)
    }

    @Test
    fun simpanPertama_tanpaLogo_logoNull() = runBlocking {
        repository.save(ShopProfileInput(name = "Toko"))

        assertNull(repository.get().logoPath)
    }
}

private class InMemoryShopProfileDao : ShopProfileDao {
    val row = MutableStateFlow<ShopProfileEntity?>(null)

    override fun observe(): Flow<ShopProfileEntity?> = row

    override suspend fun get(): ShopProfileEntity? = row.value

    override suspend fun save(profile: ShopProfileEntity) {
        row.value = profile
    }
}
