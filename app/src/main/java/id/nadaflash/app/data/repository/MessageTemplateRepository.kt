package id.nadaflash.app.data.repository

import id.nadaflash.app.data.local.dao.MessageTemplateDao
import id.nadaflash.app.domain.message.WhatsAppTemplates
import id.nadaflash.app.domain.model.ServiceStatus
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Template pesan WhatsApp: milik pemilik bila pernah diubah, selain itu bawaan di
 * [WhatsAppTemplates]. Layar pengeditan template dibuat di Tahap 5.
 */
@Singleton
class MessageTemplateRepository @Inject constructor(
    private val dao: MessageTemplateDao
) {
    suspend fun bodyFor(key: String): String =
        dao.get(key)?.body?.takeIf { it.isNotBlank() } ?: WhatsAppTemplates.defaultFor(key)

    suspend fun bodyFor(status: ServiceStatus): String = bodyFor(status.name)
}
