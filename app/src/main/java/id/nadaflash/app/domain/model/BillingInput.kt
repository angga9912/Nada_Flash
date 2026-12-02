package id.nadaflash.app.domain.model

/**
 * Biaya final dan garansi sebuah service, diisi pemilik saat service selesai
 * (atau diubah kapan saja sesudahnya).
 *
 * Uang dalam Rupiah utuh. [warrantyDays] = 0 berarti tanpa garansi; garansi baru mulai
 * berlaku sejak HP diambil.
 */
data class BillingInput(
    val laborCost: Long,
    val discount: Long,
    val warrantyDays: Int
)
