package id.nadaflash.app.data.repository

import id.nadaflash.app.data.local.dao.MessageTemplateDao
import id.nadaflash.app.data.local.entity.MessageTemplateEntity
import id.nadaflash.app.domain.message.WhatsAppTemplates
import id.nadaflash.app.domain.model.ServiceStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Template pesan WhatsApp: milik pemilik bila pernah diubah, selain itu bawaan di
 * [WhatsAppTemplates]. Diedit di Pengaturan, layar Template WhatsApp.
 */
@Singleton
class MessageTemplateRepository @Inject constructor(
    private val dao: MessageTemplateDao
) {
    suspend fun bodyFor(key: String): String =
        dao.get(key)?.body?.takeIf { it.isNotBlank() } ?: WhatsAppTemplates.defaultFor(key)

    suspend fun bodyFor(status: ServiceStatus): String = bodyFor(status.name)

    /** Template buatan pemilik saja, kunci = nama status; yang tidak ada di sini memakai bawaan. */
    fun observeCustomBodies(): Flow<Map<String, String>> = dao.observeAll().map { rows ->
        rows.filter { it.body.isNotBlank() }.associate { it.templateKey to it.body }
    }

    /**
     * Menyimpan template buatan pemilik. Isi yang kosong atau sama dengan bawaan tidak disimpan
     * sebagai baris sendiri, sehingga template ikut membaik bila bawaannya diperbarui nanti.
     */
    suspend fun save(key: String, body: String) {
        val clean = body.trim()
        if (clean.isEmpty() || clean == WhatsAppTemplates.defaultFor(key)) {
            dao.reset(key)
        } else {
            dao.save(MessageTemplateEntity(key, clean))
        }
    }

    /** Kembali ke template bawaan dengan menghapus baris milik pemilik. */
    suspend fun reset(key: String) = dao.reset(key)
}
