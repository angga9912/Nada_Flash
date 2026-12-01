package id.nadaflash.app.data.repository

import id.nadaflash.app.data.seed.PhoneModelSeed
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneModelRepositoryTest {

    private val dao = FakePhoneModelDao()
    private val repository = PhoneModelRepository(dao)

    @Test
    fun seed_tidakAdaPasanganGandaDanTidakAdaYangKosong() {
        val models = PhoneModelSeed.models()

        assertTrue(models.isNotEmpty())
        assertTrue(models.all { it.brand.isNotBlank() && it.model.isNotBlank() })
        assertTrue(models.none { it.isCustom })
        val keys = models.map { it.brand.lowercase() to it.model.lowercase() }
        assertEquals("Ada pasangan merek+tipe ganda di seed", keys.size, keys.toSet().size)
    }

    @Test
    fun ensureSeeded_mengisiBilaKosongDanTidakMenggandakan() = runBlocking {
        repository.ensureSeeded()
        val afterFirst = dao.rows.size

        repository.ensureSeeded()

        assertTrue(afterFirst > 0)
        assertEquals(afterFirst, dao.rows.size)
    }

    @Test
    fun ensureSeeded_tidakMenyentuhTabelYangSudahBerisi() = runBlocking {
        repository.recordUsage("Merek Sendiri", "Tipe Sendiri")

        repository.ensureSeeded()

        assertEquals(1, dao.rows.size)
    }

    @Test
    fun suggestBrands_cocokAwalanTanpaPeduliHurufBesar() = runBlocking {
        repository.ensureSeeded()

        val result = repository.suggestBrands("sam")

        assertTrue(result.contains("Samsung"))
        assertTrue(result.all { it.startsWith("sam", ignoreCase = true) })
    }

    @Test
    fun suggestBrands_yangSeringDipakaiDiAtas() = runBlocking {
        repository.recordUsage("Zeta", "Z1")
        repository.recordUsage("Alfa", "A1")
        repository.recordUsage("Zeta", "Z1")

        val result = repository.suggestBrands("")

        assertEquals(listOf("Zeta", "Alfa"), result)
    }

    @Test
    fun suggestModels_kosongBilaMerekBelumDiisi() = runBlocking {
        repository.ensureSeeded()

        assertTrue(repository.suggestModels("  ", "a").isEmpty())
    }

    @Test
    fun suggestModels_mencariDiBagianMananyaDanHanyaUntukMerekItu() = runBlocking {
        repository.recordUsage("Samsung", "Galaxy A15")
        repository.recordUsage("Samsung", "Galaxy S24")
        repository.recordUsage("Oppo", "A15")

        val result = repository.suggestModels("samsung", "a15")

        assertEquals(listOf("Galaxy A15"), result)
    }

    @Test
    fun recordUsage_tipeBaruDisimpanSebagaiBuatanPengguna() = runBlocking {
        repository.recordUsage("  Samsung ", " Galaxy Baru ")

        val row = dao.rows.single()
        assertEquals("Samsung", row.brand)
        assertEquals("Galaxy Baru", row.model)
        assertEquals(1, row.usageCount)
        assertTrue(row.isCustom)
    }

    @Test
    fun recordUsage_tipeSudahAdaMenaikkanHitunganTanpaBarisBaru() = runBlocking {
        repository.recordUsage("Samsung", "Galaxy A15")

        repository.recordUsage("samsung", "GALAXY a15")

        val row = dao.rows.single()
        assertEquals(2, row.usageCount)
    }

    @Test
    fun recordUsage_tipeBawaanTetapBukanBuatanPengguna() = runBlocking {
        repository.ensureSeeded()
        val seeded = dao.rows.first()

        repository.recordUsage(seeded.brand, seeded.model)

        val row = dao.rows.single { it.id == seeded.id }
        assertEquals(1, row.usageCount)
        assertFalse(row.isCustom)
    }

    @Test
    fun recordUsage_teksKosongDiabaikan() = runBlocking {
        repository.recordUsage("", "Galaxy")
        repository.recordUsage("Samsung", "   ")

        assertTrue(dao.rows.isEmpty())
    }
}
