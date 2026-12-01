package id.nadaflash.app.security

/** Enkripsi data sensitif (mis. PIN/pola HP pelanggan) sebelum masuk database. */
interface SecretCipher {
    fun encrypt(plainText: String): String

    /** Mengembalikan null bila data tidak bisa dibuka (mis. kunci Keystore sudah hilang). */
    fun decrypt(encoded: String): String?
}
