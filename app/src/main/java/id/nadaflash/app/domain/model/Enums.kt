package id.nadaflash.app.domain.model

// Semua enum disimpan ke database sebagai NAMA konstanta (String) -> jangan di-rename
// setelah ada data. Ubah [label] saja bila ingin mengganti teks tampilan.

/** Jenis transaksi pembayaran pada sebuah service. */
enum class PaymentType(val label: String) {
    DOWN_PAYMENT("DP"),
    SETTLEMENT("Pelunasan"),

    /** Pengembalian uang ke pelanggan (mis. service batal setelah DP). Nominalnya NEGATIF. */
    REFUND("Pengembalian")
}

/** Metode bayar. Hanya dicatat manual (tidak ada integrasi payment gateway). */
enum class PaymentMethod(val label: String) {
    CASH("Tunai"),
    TRANSFER("Transfer"),
    QRIS("QRIS")
}

/** Alasan stok sparepart berubah; tiap perubahan stok selalu punya satu baris mutasi. */
enum class StockMovementType(val label: String) {
    INITIAL("Stok awal"),
    RESTOCK("Restock"),
    USED_IN_SERVICE("Dipakai service"),
    RETURNED_FROM_SERVICE("Kembali dari service"),
    ADJUSTMENT("Penyesuaian")
}

/** Jenis kunci layar HP pelanggan (opsional, untuk keperluan teknisi). */
enum class ScreenLockType(val label: String) {
    NONE("Tanpa kunci"),
    PIN("PIN"),
    PASSWORD("Password"),
    PATTERN("Pola")
}

/** Jenis entri di riwayat service. */
enum class ServiceLogType {
    /** Perubahan status (dari form ubah status). */
    STATUS_CHANGE,

    /** Catatan pengerjaan bebas tanpa mengubah status. */
    NOTE
}
