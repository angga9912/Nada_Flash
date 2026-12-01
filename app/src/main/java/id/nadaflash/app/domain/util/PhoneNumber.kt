package id.nadaflash.app.domain.util

/**
 * Normalisasi nomor HP Indonesia.
 *
 * Nomor disimpan dalam SATU bentuk (angka saja, awalan 0) supaya "0812-3456-7890",
 * "+62 812 3456 7890" dan "6281234567890" dikenali sebagai nomor yang sama.
 * Bentuk internasional untuk WhatsApp (62812...) dibuat saat dibutuhkan lewat [toWhatsApp].
 */
object PhoneNumber {

    /** Bentuk simpan: angka saja dengan awalan 0. Contoh: "+62 812-3456-7890" -> "081234567890". */
    fun normalize(input: String): String {
        var digits = input.filter { it.isDigit() }
        if (digits.startsWith("00")) digits = digits.drop(2) // 0062812... -> 62812...
        return when {
            digits.isEmpty() -> ""
            digits.startsWith("62") -> "0" + digits.drop(2).trimStart('0')
            digits.startsWith("0") -> digits
            digits.startsWith("8") -> "0$digits"
            else -> digits
        }
    }

    /** Format untuk tautan wa.me (tanpa +). Contoh: "081234567890" -> "6281234567890". */
    fun toWhatsApp(input: String): String {
        val local = normalize(input)
        return when {
            local.isEmpty() -> ""
            local.startsWith("0") -> "62" + local.drop(1)
            else -> local
        }
    }

    /** Apakah teks pencarian terlihat seperti nomor telepon (hanya angka dan pemisah umum)? */
    fun isPhoneLike(query: String): Boolean {
        val text = query.trim()
        return text.any { it.isDigit() } && text.all { it.isDigit() || it in " +-()." }
    }

    /**
     * Kunci pencarian untuk kolom nama/nomor pelanggan.
     * - Mirip nomor: angka saja; awalan 62 diubah ke 0 bila cukup panjang (agar "62812" cocok dengan "0812...").
     * - Selain itu (nama, atau nama bercampur angka seperti "Budi 2"): teks apa adanya, dipangkas.
     */
    fun searchKey(query: String): String {
        val text = query.trim()
        if (!isPhoneLike(text)) return text
        var digits = text.filter { it.isDigit() }
        if (digits.startsWith("0062")) digits = digits.drop(2)
        if (digits.startsWith("62") && digits.length >= 4) {
            digits = "0" + digits.drop(2).trimStart('0')
        }
        return digits
    }
}
