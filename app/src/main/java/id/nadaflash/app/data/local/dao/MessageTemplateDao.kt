package id.nadaflash.app.data.local.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import id.nadaflash.app.data.local.entity.MessageTemplateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageTemplateDao {

    @Query("SELECT * FROM message_templates")
    fun observeAll(): Flow<List<MessageTemplateEntity>>

    @Query("SELECT * FROM message_templates WHERE templateKey = :key")
    suspend fun get(key: String): MessageTemplateEntity?

    @Upsert
    suspend fun save(template: MessageTemplateEntity)

    /** "Reset ke default" = hapus baris; repository lalu memakai template bawaan di kode. */
    @Query("DELETE FROM message_templates WHERE templateKey = :key")
    suspend fun reset(key: String)
}
