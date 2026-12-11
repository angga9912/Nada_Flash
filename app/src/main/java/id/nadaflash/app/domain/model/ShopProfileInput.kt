package id.nadaflash.app.domain.model

/** Isian form Profil Toko. Logo tidak termasuk (tidak diubah oleh form ini). */
data class ShopProfileInput(
    val name: String,
    val address: String = "",
    val phone: String = "",
    val receiptFooter: String = "",
    val termsAndConditions: String = "",
    val defaultWarrantyDays: Int = 0
)
