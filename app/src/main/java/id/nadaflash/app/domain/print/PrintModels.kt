package id.nadaflash.app.domain.print

/**
 * Lebar kertas printer thermal. [columns] adalah jumlah karakter per baris pada font standar
 * printer ESC/POS: kertas 58 mm punya 384 titik dan 80 mm punya 576 titik, tiap karakter
 * selebar 12 titik.
 */
enum class ThermalPaper(
    val label: String,
    val columns: Int,
    /** Printer 80 mm umumnya punya pemotong kertas; 58 mm umumnya tidak. */
    val cutAfter: Boolean
) {
    MM_58("58 mm", 32, false),
    MM_80("80 mm", 48, true);

    companion object {
        val DEFAULT = MM_58

        /** Nilai tersimpan yang tidak dikenal kembali ke [DEFAULT] agar aplikasi tidak macet. */
        fun fromName(name: String?): ThermalPaper = entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}

/**
 * Satu baris cetak. Perataan kiri, tengah, dan kanan sudah dikerjakan dengan spasi oleh
 * [ThermalReceiptFormatter], sehingga printer cukup mencetak apa adanya. [large] berarti tinggi
 * dua kali lipat tanpa melebarkan karakter, jadi jumlah kolom tetap sama.
 */
data class ThermalLine(
    val text: String,
    val bold: Boolean = false,
    val large: Boolean = false
)

/** Printer yang sudah dipasangkan di Bluetooth HP. */
data class PrinterDevice(
    val address: String,
    val name: String,
    /** True bila Android menggolongkan perangkat ini sebagai printer; dipakai untuk mengurutkan daftar. */
    val looksLikePrinter: Boolean = false
)

/** Pilihan printer yang disimpan di HP. */
data class PrinterSettings(
    val address: String? = null,
    val name: String? = null,
    val paper: ThermalPaper = ThermalPaper.DEFAULT
) {
    val isConfigured: Boolean get() = !address.isNullOrBlank()

    val displayName: String get() = name?.takeIf { it.isNotBlank() } ?: address.orEmpty()
}

/** Penyebab gagal cetak; [PrintException.message] sudah berupa kalimat siap tampil. */
enum class PrintFailure {
    NOT_CONFIGURED,
    NO_PERMISSION,
    UNAVAILABLE,
    BLUETOOTH_OFF,
    CONNECT_FAILED,
    WRITE_FAILED
}

class PrintException(val failure: PrintFailure, message: String) : Exception(message)
