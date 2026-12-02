package id.nadaflash.app.ui.common

import android.content.Context
import android.content.Intent
import android.net.Uri
import id.nadaflash.app.domain.util.WhatsAppLink

/**
 * Membuka chat WhatsApp dengan pesan terisi.
 * @return false bila nomor tidak valid atau tidak ada aplikasi yang bisa membuka tautan
 */
fun Context.openWhatsAppChat(phone: String, message: String? = null): Boolean {
    val link = WhatsAppLink.build(phone, message) ?: return false
    return try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
        true
    } catch (e: Exception) {
        false
    }
}
