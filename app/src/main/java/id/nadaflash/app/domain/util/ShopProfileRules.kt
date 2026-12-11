package id.nadaflash.app.domain.util

import id.nadaflash.app.domain.model.ShopProfileInput

/** Aturan isian Profil Toko (batas panjang dirapikan di sini, bukan di layar). */
object ShopProfileRules {

    const val MAX_NAME = 60
    const val MAX_ADDRESS = 200
    const val MAX_PHONE = 30
    const val MAX_FOOTER = 120
    const val MAX_TERMS = 1_200
    const val MAX_WARRANTY_DAYS = 365

    /** Pesan bila nama kosong; dipakai juga oleh layar untuk validasi langsung. */
    const val NAME_REQUIRED_MESSAGE = "Nama toko wajib diisi."

    fun nameError(name: String): String? = when {
        name.isBlank() -> NAME_REQUIRED_MESSAGE
        name.trim().length > MAX_NAME -> "Nama toko maksimal $MAX_NAME karakter."
        else -> null
    }

    /**
     * Merapikan dan memeriksa isian.
     * @throws IllegalArgumentException berpesan Indonesia bila ada yang tidak valid
     */
    fun clean(input: ShopProfileInput): ShopProfileInput {
        nameError(input.name)?.let { throw IllegalArgumentException(it) }
        val address = input.address.lines().joinToString("\n") { it.trim() }.trim()
        val phone = input.phone.trim()
        val footer = input.receiptFooter.trim()
        val terms = input.termsAndConditions.lines().joinToString("\n") { it.trim() }.trim()

        require(address.length <= MAX_ADDRESS) { "Alamat maksimal $MAX_ADDRESS karakter." }
        require(phone.length <= MAX_PHONE) { "Nomor telepon maksimal $MAX_PHONE karakter." }
        require(footer.length <= MAX_FOOTER) { "Catatan kaki nota maksimal $MAX_FOOTER karakter." }
        require(terms.length <= MAX_TERMS) { "Syarat & ketentuan maksimal $MAX_TERMS karakter." }
        require(input.defaultWarrantyDays in 0..MAX_WARRANTY_DAYS) {
            "Garansi bawaan harus 0 sampai $MAX_WARRANTY_DAYS hari."
        }
        return ShopProfileInput(
            name = input.name.trim(),
            address = address,
            phone = phone,
            receiptFooter = footer,
            termsAndConditions = terms,
            defaultWarrantyDays = input.defaultWarrantyDays
        )
    }
}
