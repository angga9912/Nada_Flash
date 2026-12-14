package id.nadaflash.app.data.repository

import id.nadaflash.app.data.local.dao.MessageTemplateDao
import id.nadaflash.app.data.local.entity.MessageTemplateEntity
import id.nadaflash.app.domain.message.WhatsAppTemplates
import id.nadaflash.app.domain.model.ServiceStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class MessageTemplateRepositoryTest {

    private val dao = FakeMessageTemplateDao()
    private val repository = MessageTemplateRepository(dao)

    @Test
    fun tanpaTemplateTersimpan_memakaiBawaan() = runBlocking {
        assertEquals(
            WhatsAppTemplates.defaultFor(ServiceStatus.DONE),
            repository.bodyFor(ServiceStatus.DONE)
        )
    }

    @Test
    fun templateBuatanPemilik_menimpaBawaan() = runBlocking {
        dao.rows[ServiceStatus.DONE.name] = MessageTemplateEntity(ServiceStatus.DONE.name, "Sudah jadi, {nama}!")

        assertEquals("Sudah jadi, {nama}!", repository.bodyFor(ServiceStatus.DONE))
        // Status lain tidak terpengaruh.
        assertEquals(
            WhatsAppTemplates.defaultFor(ServiceStatus.RECEIVED),
            repository.bodyFor(ServiceStatus.RECEIVED)
        )
    }

    @Test
    fun templateKosong_kembaliKeBawaan() = runBlocking {
        dao.rows[ServiceStatus.DONE.name] = MessageTemplateEntity(ServiceStatus.DONE.name, "   ")

        assertEquals(
            WhatsAppTemplates.defaultFor(ServiceStatus.DONE),
            repository.bodyFor(ServiceStatus.DONE)
        )
    }

    @Test
    fun simpan_isiBaruMenimpaBawaanDanDirapikan() = runBlocking {
        repository.save(ServiceStatus.DONE.name, "  Sudah jadi, {nama}!  \n")

        assertEquals("Sudah jadi, {nama}!", dao.rows[ServiceStatus.DONE.name]?.body)
        assertEquals("Sudah jadi, {nama}!", repository.bodyFor(ServiceStatus.DONE))
    }

    @Test
    fun simpan_samaDenganBawaan_menghapusBarisPemilik() = runBlocking {
        dao.rows[ServiceStatus.DONE.name] = MessageTemplateEntity(ServiceStatus.DONE.name, "Lama")

        repository.save(ServiceStatus.DONE.name, WhatsAppTemplates.defaultFor(ServiceStatus.DONE))

        assertEquals(null, dao.rows[ServiceStatus.DONE.name])
    }

    @Test
    fun simpan_kosong_menghapusBarisPemilik() = runBlocking {
        dao.rows[ServiceStatus.DONE.name] = MessageTemplateEntity(ServiceStatus.DONE.name, "Lama")

        repository.save(ServiceStatus.DONE.name, "   ")

        assertEquals(null, dao.rows[ServiceStatus.DONE.name])
    }

    @Test
    fun reset_kembaliKeBawaan() = runBlocking {
        dao.rows[ServiceStatus.DONE.name] = MessageTemplateEntity(ServiceStatus.DONE.name, "Lama")

        repository.reset(ServiceStatus.DONE.name)

        assertEquals(
            WhatsAppTemplates.defaultFor(ServiceStatus.DONE),
            repository.bodyFor(ServiceStatus.DONE)
        )
    }

    @Test
    fun observeCustomBodies_hanyaMemuatYangBerisi() = runBlocking {
        dao.rows[ServiceStatus.DONE.name] = MessageTemplateEntity(ServiceStatus.DONE.name, "Jadi")
        dao.rows[ServiceStatus.RECEIVED.name] = MessageTemplateEntity(ServiceStatus.RECEIVED.name, " ")

        val custom = repository.observeCustomBodies().first()

        assertEquals(mapOf(ServiceStatus.DONE.name to "Jadi"), custom)
    }

    @Test
    fun kunciKhusus_bisaDipakai() = runBlocking {
        assertEquals(
            WhatsAppTemplates.defaultFor(MessageTemplateEntity.KEY_RECEIPT),
            repository.bodyFor(MessageTemplateEntity.KEY_RECEIPT)
        )
    }
}

private class FakeMessageTemplateDao : MessageTemplateDao {
    val rows = mutableMapOf<String, MessageTemplateEntity>()

    override fun observeAll(): Flow<List<MessageTemplateEntity>> = flowOf(rows.values.toList())

    override suspend fun get(key: String): MessageTemplateEntity? = rows[key]

    override suspend fun save(template: MessageTemplateEntity) {
        rows[template.templateKey] = template
    }

    override suspend fun reset(key: String) {
        rows.remove(key)
    }
}
