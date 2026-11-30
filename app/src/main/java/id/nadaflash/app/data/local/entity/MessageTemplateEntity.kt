package id.nadaflash.app.data.local.entity

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * Template pesan WhatsApp yang bisa diedit pemilik.
 *
 * [templateKey] = nama ServiceStatus (mis. "DONE" untuk pesan "HP sudah selesai") atau
 * salah satu kunci khusus di companion. Baris yang belum ada = pakai template bawaan di kode
 * (dibuat di Tahap 5), jadi "reset ke default" cukup menghapus barisnya.
 *
 * Placeholder yang didukung di [body]:
 * {nama} {nomor_service} {tipe_hp} {total} {sisa} {toko} {garansi_sampai}
 */
@Entity(tableName = "message_templates")
data class MessageTemplateEntity(
    @PrimaryKey val templateKey: String,
    val body: String
) {
    companion object {
        const val KEY_RECEIPT = "RECEIPT"
        const val KEY_WARRANTY_REMINDER = "WARRANTY_REMINDER"
    }
}
