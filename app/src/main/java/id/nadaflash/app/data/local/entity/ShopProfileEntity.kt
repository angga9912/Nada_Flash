package id.nadaflash.app.data.local.entity

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * Profil toko untuk kop nota (hanya SATU baris, id selalu 1).
 *
 * Disimpan di Room (bukan DataStore) supaya ikut terbawa saat backup/restore database.
 * Pengaturan keamanan (PIN/biometrik) sengaja TIDAK di sini: itu spesifik perangkat dan
 * disimpan terpisah (Tahap 6) agar tidak ikut ter-restore ke HP lain.
 *
 * Baris belum ada = repository mengembalikan ShopProfileEntity() berisi nilai default.
 */
@Entity(tableName = "shop_profile")
data class ShopProfileEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val name: String = "Nada Flash.id",
    val address: String = "",
    val phone: String = "",
    /** Path RELATIF terhadap filesDir; null = nota tanpa logo. */
    val logoPath: String? = null,
    val receiptFooter: String = "Terima kasih atas kepercayaan Anda.",
    val termsAndConditions: String = DEFAULT_TERMS,
    /** Garansi bawaan (hari) yang terisi otomatis di service baru. */
    val defaultWarrantyDays: Int = 7
) {
    companion object {
        const val SINGLETON_ID = 1

        /** Teks awal syarat & ketentuan; pemilik bebas mengubahnya di Pengaturan. */
        val DEFAULT_TERMS: String = """
            1. Mohon bawa tanda terima ini saat mengambil perangkat.
            2. Perangkat yang tidak diambil lebih dari 30 hari setelah diberitahu selesai berada di luar tanggung jawab kami.
            3. Kami tidak bertanggung jawab atas hilangnya data; mohon cadangkan data sebelum service.
            4. Garansi hanya untuk kerusakan yang sama dan batal bila perangkat terkena air, terbanting, atau dibongkar pihak lain.
        """.trimIndent()
    }
}
