package id.nadaflash.app.domain.message

import id.nadaflash.app.data.local.entity.MessageTemplateEntity
import id.nadaflash.app.domain.model.ServiceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsAppTemplatesTest {

    private val known = setOf(
        "nama", "nomor_service", "tipe_hp", "estimasi", "total", "sisa", "toko", "garansi_sampai"
    )

    private fun placeholdersIn(template: String): Set<String> =
        Regex("""\{([a-z_]+)\}""").findAll(template).map { it.groupValues[1] }.toSet()

    @Test
    fun render_mengisiSemuaPlaceholder() {
        val result = WhatsAppTemplates.render(
            "Halo {nama}, {tipe_hp} nomor {nomor_service}.",
            mapOf("nama" to "Budi", "tipe_hp" to "Samsung A15", "nomor_service" to "SRV-1")
        )

        assertEquals("Halo Budi, Samsung A15 nomor SRV-1.", result)
    }

    @Test
    fun render_placeholderYangSamaDiisiSemua() {
        val result = WhatsAppTemplates.render("{nama} {nama}", mapOf("nama" to "Sari"))

        assertEquals("Sari Sari", result)
    }

    @Test
    fun render_placeholderTakDikenalDibiarkan() {
        val result = WhatsAppTemplates.render("Halo {nama} {salah_ketik}", mapOf("nama" to "Budi"))

        assertEquals("Halo Budi {salah_ketik}", result)
    }

    @Test
    fun render_nilaiYangMengandungKurungTidakDiisiUlang() {
        val result = WhatsAppTemplates.render(
            "{nama} / {toko}",
            mapOf("nama" to "{toko}", "toko" to "Nada Flash")
        )

        assertEquals("{toko} / Nada Flash", result)
    }

    @Test
    fun render_tanpaPlaceholderTidakBerubah() {
        assertEquals("Terima kasih", WhatsAppTemplates.render("Terima kasih", emptyMap()))
    }

    @Test
    fun setiapStatusPunyaTemplateBawaanYangMenyebutPelangganDanNomor() {
        ServiceStatus.entries.forEach { status ->
            val template = WhatsAppTemplates.defaultFor(status)
            assertTrue("${status.name} harus menyapa pelanggan", template.contains("{nama}"))
            assertTrue("${status.name} harus menyebut nomor service", template.contains("{nomor_service}"))
        }
    }

    @Test
    fun templateBawaanHanyaMemakaiPlaceholderYangDikenal() {
        val keys = ServiceStatus.entries.map { it.name } + listOf(
            MessageTemplateEntity.KEY_RECEIPT,
            MessageTemplateEntity.KEY_WARRANTY_REMINDER,
            "KUNCI_TAK_DIKENAL"
        )
        keys.forEach { key ->
            val unknown = placeholdersIn(WhatsAppTemplates.defaultFor(key)) - known
            assertTrue("$key memakai placeholder asing: $unknown", unknown.isEmpty())
        }
    }

    @Test
    fun templateSelesaiMemuatTotalDanSisa() {
        val template = WhatsAppTemplates.defaultFor(ServiceStatus.DONE)

        assertTrue(template.contains("{total}"))
        assertTrue(template.contains("{sisa}"))
    }

    @Test
    fun templateDiambilMenyebutGaransi() {
        assertTrue(WhatsAppTemplates.defaultFor(ServiceStatus.PICKED_UP).contains("{garansi_sampai}"))
    }

    @Test
    fun kunciTakDikenal_memakaiTemplateUmum() {
        val template = WhatsAppTemplates.defaultFor("KUNCI_TAK_DIKENAL")

        assertFalse(template.isBlank())
        assertTrue(template.contains("{nama}"))
    }
}
