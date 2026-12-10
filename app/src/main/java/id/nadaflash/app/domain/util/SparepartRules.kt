package id.nadaflash.app.domain.util

import id.nadaflash.app.domain.model.SparepartInput

/** Aturan data master sparepart, dipakai bersama oleh form dan repository. */
object SparepartRules {

    const val MAX_NAME_LENGTH = 100

    const val DUPLICATE_MESSAGE = "Sparepart dengan nama dan kategori yang sama sudah ada."
    const val NOT_FOUND_MESSAGE = "Sparepart tidak ditemukan."
    const val ARCHIVED_MESSAGE = "Sparepart ini sudah diarsipkan."

    /** Merapikan isian: spasi di tepi dibuang, kompatibilitas kosong menjadi null. */
    fun normalize(input: SparepartInput): SparepartInput = input.copy(
        name = input.name.trim(),
        category = input.category.trim(),
        compatibility = input.compatibility?.trim()?.takeIf { it.isNotEmpty() }
    )

    /** Pesan kesalahan untuk kolom nama, atau null bila sudah benar. */
    fun nameError(name: String): String? = when {
        name.isBlank() -> "Nama sparepart wajib diisi"
        name.trim().length > MAX_NAME_LENGTH -> "Nama terlalu panjang (maksimal $MAX_NAME_LENGTH huruf)"
        else -> null
    }

    /** Pesan kesalahan pertama untuk [input], atau null bila bisa disimpan. */
    fun validate(input: SparepartInput): String? =
        nameError(input.name)
            ?: when {
                input.buyPrice < 0 -> "Harga beli tidak boleh negatif."
                input.sellPrice < 0 -> "Harga jual tidak boleh negatif."
                input.minStock < 0 -> "Batas stok minimal tidak boleh negatif."
                else -> null
            }

    /**
     * Saran kategori saat mengetik: yang mengandung [typed] (tanpa beda huruf besar/kecil),
     * kecuali yang sudah persis sama. Isian kosong menampilkan [limit] kategori pertama.
     */
    fun suggestCategories(all: List<String>, typed: String, limit: Int = 8): List<String> {
        val needle = typed.trim()
        return all.asSequence()
            .filter { it.isNotBlank() }
            .filter { needle.isEmpty() || it.contains(needle, ignoreCase = true) }
            .filterNot { it.equals(needle, ignoreCase = true) }
            .take(limit)
            .toList()
    }
}
