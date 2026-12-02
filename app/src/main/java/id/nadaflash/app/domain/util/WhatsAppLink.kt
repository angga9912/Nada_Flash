package id.nadaflash.app.domain.util

import java.net.URLEncoder

/** Tautan wa.me untuk membuka chat WhatsApp dengan pesan yang sudah terisi. */
object WhatsAppLink {

    /**
     * @return tautan, atau null bila [phone] tidak berisi nomor yang bisa dipakai.
     *         Pesan kosong menghasilkan tautan ke chat saja.
     */
    fun build(phone: String, message: String? = null): String? {
        val number = PhoneNumber.toWhatsApp(phone)
        if (number.isEmpty()) return null
        val text = message?.trim().orEmpty()
        if (text.isEmpty()) return "https://wa.me/$number"
        // URLEncoder memakai "+" untuk spasi (gaya form); di bagian query wa.me harus "%20".
        val encoded = URLEncoder.encode(text, "UTF-8").replace("+", "%20")
        return "https://wa.me/$number?text=$encoded"
    }
}
