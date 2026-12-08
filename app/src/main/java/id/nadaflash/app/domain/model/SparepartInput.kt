package id.nadaflash.app.domain.model

/**
 * Data master sparepart yang diisi pemilik (stok TIDAK termasuk: stok hanya berubah lewat
 * mutasi, supaya selalu bisa diaudit).
 *
 * Uang dalam Rupiah utuh.
 */
data class SparepartInput(
    val name: String,
    val category: String = "",
    /** Tipe HP yang cocok, teks bebas dipisah koma (mis. "Samsung A12, A13"); null = tidak diisi. */
    val compatibility: String? = null,
    val buyPrice: Long = 0,
    val sellPrice: Long = 0,
    /** Stok dianggap menipis bila jumlahnya sama dengan atau di bawah angka ini. */
    val minStock: Int = 2
)

/** Tingkat ketersediaan stok untuk penanda di daftar. */
enum class StockLevel(val label: String) {
    OUT("Habis"),
    LOW("Menipis"),
    OK("Tersedia");

    companion object {
        /** Habis bila tidak ada isi; menipis bila sama dengan atau di bawah batas minimal. */
        fun of(stock: Int, minStock: Int): StockLevel = when {
            stock <= 0 -> OUT
            stock <= minStock -> LOW
            else -> OK
        }
    }
}
