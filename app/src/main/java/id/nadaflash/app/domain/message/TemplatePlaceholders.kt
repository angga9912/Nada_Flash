package id.nadaflash.app.domain.message

/**
 * Daftar placeholder yang bisa dipakai di template WhatsApp, beserta contoh nilainya untuk
 * pratinjau di layar edit template. Kuncinya harus sama dengan yang diisi oleh pesan asli.
 */
object TemplatePlaceholders {

    /** Satu placeholder: [key] tanpa kurung kurawal, [label] untuk pemilik, [sample] untuk pratinjau. */
    data class Item(val key: String, val label: String, val sample: String) {
        val token: String get() = "{$key}"
    }

    /** Hasil menyisipkan teks: isi baru dan posisi kursor sesudahnya. */
    data class Edit(val text: String, val cursor: Int)

    /** Batas panjang template; tautan WhatsApp memuat isi pesan, jadi jangan terlalu panjang. */
    const val MAX_LENGTH = 1000

    private const val DEFAULT_SHOP_SAMPLE = "Nada Flash"

    private val TOKEN = Regex("""\{([^{}\n]{1,30})\}""")

    val all: List<Item> = listOf(
        Item("nama", "Nama pelanggan", "Budi"),
        Item("nomor_service", "Nomor service", "SRV-20261214-001"),
        Item("tipe_hp", "Tipe HP", "Samsung A15"),
        Item("estimasi", "Estimasi biaya", "Rp 350.000"),
        Item("total", "Total biaya", "Rp 450.000"),
        Item("sisa", "Sisa pembayaran", "Rp 200.000"),
        Item("toko", "Nama toko", DEFAULT_SHOP_SAMPLE),
        Item("garansi_sampai", "Garansi sampai", "14 Mar 2027")
    )

    private val knownKeys: Set<String> = all.map { it.key }.toSet()

    /** Nilai contoh untuk pratinjau; nama toko memakai nama asli bila sudah diisi. */
    fun sampleValues(shopName: String): Map<String, String> =
        all.associate { item ->
            item.key to if (item.key == "toko" && shopName.isNotBlank()) shopName else item.sample
        }

    /**
     * Isian dalam kurung kurawal yang bukan placeholder dikenal, mis. salah ketik atau huruf
     * besar. Pesan asli membiarkannya apa adanya, jadi pemilik perlu diberi tahu.
     */
    fun unknownIn(template: String): List<String> =
        TOKEN.findAll(template)
            .filter { it.groupValues[1] !in knownKeys }
            .map { it.value }
            .distinct()
            .toList()

    /** Menyisipkan placeholder [key] di posisi kursor, atau menggantikan teks yang sedang dipilih. */
    fun insertAt(text: String, selectionStart: Int, selectionEnd: Int, key: String): Edit {
        val start = minOf(selectionStart, selectionEnd).coerceIn(0, text.length)
        val end = maxOf(selectionStart, selectionEnd).coerceIn(0, text.length)
        val token = "{$key}"
        return Edit(text.substring(0, start) + token + text.substring(end), start + token.length)
    }
}
