package id.nadaflash.app.domain.message

import id.nadaflash.app.domain.model.ServiceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TemplatePlaceholdersTest {

    @Test
    fun semuaPlaceholderBawaanTerdaftar() {
        val keys = TemplatePlaceholders.all.map { it.key }.toSet()
        val inDefaults = (ServiceStatus.entries.map { it.name } +
            listOf("RECEIPT", "WARRANTY_REMINDER"))
            .flatMap { key ->
                Regex("""\{([a-z_]+)\}""").findAll(WhatsAppTemplates.defaultFor(key)).map { it.groupValues[1] }
            }
            .toSet()
        assertTrue("Placeholder bawaan belum terdaftar: ${inDefaults - keys}", keys.containsAll(inDefaults))
    }

    @Test
    fun kunciTidakKembar() {
        val keys = TemplatePlaceholders.all.map { it.key }
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun bawaan_tidakMemuatPlaceholderTakDikenal() {
        ServiceStatus.entries.forEach { status ->
            assertEquals(emptyList<String>(), TemplatePlaceholders.unknownIn(WhatsAppTemplates.defaultFor(status)))
        }
    }

    @Test
    fun pratinjau_semuaPlaceholderTerisi() {
        ServiceStatus.entries.forEach { status ->
            val preview = WhatsAppTemplates.render(
                WhatsAppTemplates.defaultFor(status),
                TemplatePlaceholders.sampleValues("")
            )
            assertFalse("Pratinjau ${status.name} masih ada kurung: $preview", preview.contains("{"))
        }
    }

    @Test
    fun sampleValues_namaTokoAsliDipakaiBilaAda() {
        assertEquals("Nada Flash", TemplatePlaceholders.sampleValues("")["toko"])
        assertEquals("Nada Flash", TemplatePlaceholders.sampleValues("   ")["toko"])
        assertEquals("Toko Maju", TemplatePlaceholders.sampleValues("Toko Maju")["toko"])
    }

    @Test
    fun unknownIn_mengenaliSalahKetikDanHurufBesar() {
        val result = TemplatePlaceholders.unknownIn("Halo {nama}, {Nama} {nmaa} {tipe_hp} {nmaa}")
        assertEquals(listOf("{Nama}", "{nmaa}"), result)
    }

    @Test
    fun unknownIn_tanpaKurungMengembalikanKosong() {
        assertEquals(emptyList<String>(), TemplatePlaceholders.unknownIn("Halo, HP Anda sudah selesai."))
        assertEquals(emptyList<String>(), TemplatePlaceholders.unknownIn(""))
    }

    @Test
    fun insertAt_disisipkanDiKursor() {
        val edit = TemplatePlaceholders.insertAt("Halo , selamat", 5, 5, "nama")
        assertEquals("Halo {nama}, selamat", edit.text)
        assertEquals(11, edit.cursor)
    }

    @Test
    fun insertAt_menggantikanTeksTerpilih() {
        val edit = TemplatePlaceholders.insertAt("Halo XXX!", 5, 8, "nama")
        assertEquals("Halo {nama}!", edit.text)
        assertEquals(11, edit.cursor)
    }

    @Test
    fun insertAt_pilihanTerbalikDiperlakukanSama() {
        val edit = TemplatePlaceholders.insertAt("Halo XXX!", 8, 5, "nama")
        assertEquals("Halo {nama}!", edit.text)
    }

    @Test
    fun insertAt_posisiDiLuarBatasDirapikan() {
        assertEquals("ab{total}", TemplatePlaceholders.insertAt("ab", 99, 99, "total").text)
        assertEquals("{total}ab", TemplatePlaceholders.insertAt("ab", -3, -1, "total").text)
        assertEquals("{sisa}", TemplatePlaceholders.insertAt("", 0, 0, "sisa").text)
    }
}
