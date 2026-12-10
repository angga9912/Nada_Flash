package id.nadaflash.app.domain.util

import id.nadaflash.app.domain.model.SparepartInput
import id.nadaflash.app.domain.model.StockLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SparepartRulesTest {

    private val valid = SparepartInput(name = "LCD A12", buyPrice = 100_000, sellPrice = 150_000)

    // --- normalize ---

    @Test
    fun normalize_membuangSpasiDiTepi() {
        val result = SparepartRules.normalize(
            SparepartInput(name = "  LCD A12 ", category = " LCD ", compatibility = " A12, A13 ")
        )

        assertEquals("LCD A12", result.name)
        assertEquals("LCD", result.category)
        assertEquals("A12, A13", result.compatibility)
    }

    @Test
    fun normalize_kompatibilitasKosongMenjadiNull() {
        assertNull(SparepartRules.normalize(valid.copy(compatibility = "   ")).compatibility)
        assertNull(SparepartRules.normalize(valid.copy(compatibility = null)).compatibility)
    }

    @Test
    fun normalize_tidakMengubahAngka() {
        val result = SparepartRules.normalize(valid.copy(minStock = 5))

        assertEquals(100_000L, result.buyPrice)
        assertEquals(150_000L, result.sellPrice)
        assertEquals(5, result.minStock)
    }

    // --- nama ---

    @Test
    fun nama_kosongAtauSpasi_salah() {
        assertEquals("Nama sparepart wajib diisi", SparepartRules.nameError(""))
        assertEquals("Nama sparepart wajib diisi", SparepartRules.nameError("    "))
    }

    @Test
    fun nama_batasPanjang() {
        assertNull(SparepartRules.nameError("a".repeat(SparepartRules.MAX_NAME_LENGTH)))
        assertEquals(
            "Nama terlalu panjang (maksimal ${SparepartRules.MAX_NAME_LENGTH} huruf)",
            SparepartRules.nameError("a".repeat(SparepartRules.MAX_NAME_LENGTH + 1))
        )
    }

    @Test
    fun nama_spasiDiTepiTidakDihitungPadaBatas() {
        assertNull(SparepartRules.nameError("  " + "a".repeat(SparepartRules.MAX_NAME_LENGTH) + "  "))
    }

    // --- validate ---

    @Test
    fun validate_masukanBenar_null() {
        assertNull(SparepartRules.validate(valid))
        assertNull(SparepartRules.validate(valid.copy(buyPrice = 0, sellPrice = 0, minStock = 0)))
    }

    @Test
    fun validate_angkaNegatif_ditolak() {
        assertEquals("Harga beli tidak boleh negatif.", SparepartRules.validate(valid.copy(buyPrice = -1)))
        assertEquals("Harga jual tidak boleh negatif.", SparepartRules.validate(valid.copy(sellPrice = -1)))
        assertEquals("Batas stok minimal tidak boleh negatif.", SparepartRules.validate(valid.copy(minStock = -1)))
    }

    @Test
    fun validate_namaDiperiksaPalingDulu() {
        assertEquals(
            "Nama sparepart wajib diisi",
            SparepartRules.validate(valid.copy(name = "", buyPrice = -1))
        )
    }

    @Test
    fun validate_hargaJualDiBawahHargaBeli_boleh() {
        // Menjual rugi adalah keputusan pemilik; form hanya memberi peringatan.
        assertNull(SparepartRules.validate(valid.copy(buyPrice = 200_000, sellPrice = 150_000)))
    }

    // --- saran kategori ---

    private val categories = listOf("Baterai", "Kamera", "Konektor Cas", "LCD", "Speaker")

    @Test
    fun saran_kosong_menampilkanSemuaSesuaiBatas() {
        assertEquals(categories, SparepartRules.suggestCategories(categories, ""))
        assertEquals(categories.take(2), SparepartRules.suggestCategories(categories, "  ", limit = 2))
    }

    @Test
    fun saran_cocokSebagianTanpaBedaHurufBesarKecil() {
        assertEquals(listOf("Konektor Cas"), SparepartRules.suggestCategories(categories, "cas"))
        assertEquals(listOf("Baterai", "Kamera", "Konektor Cas", "Speaker"), SparepartRules.suggestCategories(categories, "e"))
    }

    @Test
    fun saran_yangSudahPersisSama_tidakDitampilkan() {
        assertEquals(emptyList<String>(), SparepartRules.suggestCategories(categories, "lcd"))
        assertEquals(emptyList<String>(), SparepartRules.suggestCategories(categories, " LCD "))
    }

    @Test
    fun saran_tidakAdaYangCocok_kosong() {
        assertEquals(emptyList<String>(), SparepartRules.suggestCategories(categories, "xyz"))
    }

    @Test
    fun saran_barisKosongDiabaikan() {
        assertEquals(listOf("LCD"), SparepartRules.suggestCategories(listOf("", "  ", "LCD"), ""))
    }

    // --- tingkat stok ---

    @Test
    fun tingkatStok_habis() {
        assertEquals(StockLevel.OUT, StockLevel.of(0, 2))
        assertEquals(StockLevel.OUT, StockLevel.of(0, 0))
        assertEquals(StockLevel.OUT, StockLevel.of(-1, 2))
    }

    @Test
    fun tingkatStok_menipisBilaSamaDenganAtauDiBawahBatas() {
        assertEquals(StockLevel.LOW, StockLevel.of(1, 2))
        assertEquals(StockLevel.LOW, StockLevel.of(2, 2))
    }

    @Test
    fun tingkatStok_tersediaBilaDiAtasBatas() {
        assertEquals(StockLevel.OK, StockLevel.of(3, 2))
        assertEquals(StockLevel.OK, StockLevel.of(1, 0))
    }

    @Test
    fun tingkatStok_batasNol_hanyaPeringatanSaatHabis() {
        assertEquals(StockLevel.OUT, StockLevel.of(0, 0))
        assertEquals(StockLevel.OK, StockLevel.of(1, 0))
    }
}
