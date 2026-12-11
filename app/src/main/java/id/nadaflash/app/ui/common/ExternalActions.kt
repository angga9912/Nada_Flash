package id.nadaflash.app.ui.common

import android.content.ClipData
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

/**
 * Membuka pilihan "Bagikan" (WhatsApp, email, dll.) untuk satu berkas.
 * @return false bila tidak ada aplikasi yang bisa menerimanya
 */
fun Context.shareFile(uri: Uri, mimeType: String, title: String): Boolean {
    return try {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(send, title))
        true
    } catch (e: Exception) {
        false
    }
}

/**
 * Membuka berkas di aplikasi pembaca (PDF / galeri).
 * @return false bila tidak ada aplikasi yang bisa membukanya
 */
fun Context.viewFile(uri: Uri, mimeType: String): Boolean {
    return try {
        val view = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(view)
        true
    } catch (e: Exception) {
        false
    }
}
