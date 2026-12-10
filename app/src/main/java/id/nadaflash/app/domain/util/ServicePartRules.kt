package id.nadaflash.app.domain.util

import id.nadaflash.app.domain.model.ServiceStatus

/**
 * Aturan sparepart yang terpasang pada service, sebagai fungsi murni agar mudah diuji.
 *
 * Status terkunci:
 * - Menambah atau mengubah sparepart hanya pada service yang belum final (belum Diambil/Dibatalkan),
 *   supaya tagihan dan laba service yang sudah selesai tidak berubah diam-diam.
 * - Melepas sparepart tetap boleh pada service Dibatalkan (agar barangnya bisa kembali ke stok),
 *   tetapi tidak pada service yang sudah Diambil.
 * Pemilik selalu bisa membuka kembali dengan mengubah status.
 */
object ServicePartRules {

    const val MAX_QUANTITY = 9_999

    /** Batas wajar harga satuan (Rp 1 miliar) agar jumlah x harga tidak pernah meluap. */
    const val MAX_PRICE: Long = 1_000_000_000L

    const val ORDER_NOT_FOUND_MESSAGE = "Service tidak ditemukan."
    const val NOT_FOUND_MESSAGE = "Sparepart pada service ini tidak ditemukan."

    fun canAdd(status: ServiceStatus): Boolean = !status.isFinal

    fun canRemove(status: ServiceStatus): Boolean = status != ServiceStatus.PICKED_UP

    fun requireCanAdd(status: ServiceStatus) {
        require(canAdd(status)) {
            "Sparepart tidak bisa ditambah atau diubah pada service berstatus ${status.label}. " +
                "Ubah statusnya dulu bila perlu."
        }
    }

    fun requireCanRemove(status: ServiceStatus) {
        require(canRemove(status)) {
            "Sparepart pada service yang sudah ${status.label} tidak bisa dilepas. " +
                "Ubah statusnya dulu bila perlu."
        }
    }

    fun requireQuantity(quantity: Int) {
        require(quantity in 1..MAX_QUANTITY) { "Jumlah harus 1 sampai $MAX_QUANTITY." }
    }

    fun requirePrices(buyPrice: Long, sellPrice: Long) {
        require(buyPrice >= 0) { "Harga beli tidak boleh negatif." }
        require(sellPrice >= 0) { "Harga jual tidak boleh negatif." }
        require(buyPrice <= MAX_PRICE && sellPrice <= MAX_PRICE) { "Harga terlalu besar." }
    }

    /** Nama sparepart "beli luar": spasi di tepi dibuang, wajib terisi, ada batas panjang. */
    fun cleanName(name: String): String {
        val clean = name.trim()
        SparepartRules.nameError(clean)?.let { throw IllegalArgumentException(it) }
        return clean
    }

    fun stockShortMessage(name: String, stock: Int): String =
        "Stok $name tidak cukup (tersisa $stock). Tambah stok dulu atau catat sebagai beli luar."
}
