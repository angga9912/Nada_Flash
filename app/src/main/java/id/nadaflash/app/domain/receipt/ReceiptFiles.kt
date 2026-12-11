package id.nadaflash.app.domain.receipt

/** Penamaan berkas nota yang aman dipakai di semua aplikasi pembagi. */
object ReceiptFiles {

    private val UNSAFE = Regex("[^A-Za-z0-9._-]")

    /** Contoh: "Nota_SRV-20261210-001.pdf". */
    fun fileName(kind: ReceiptKind, serviceNumber: String, format: ReceiptFormat): String {
        val safeNumber = serviceNumber.trim().replace(UNSAFE, "-").trim('-').ifEmpty { "service" }
        return "${kind.filePrefix}_$safeNumber.${format.extension}"
    }
}
