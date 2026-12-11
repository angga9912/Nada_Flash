package id.nadaflash.app.domain.receipt

import id.nadaflash.app.domain.model.ServiceStatus

/** Jenis dokumen yang dicetak untuk pelanggan. */
enum class ReceiptKind(val label: String, val title: String, val filePrefix: String) {
    /** Diberikan saat HP diterima: data perangkat, keluhan, estimasi, syarat & ketentuan. */
    INTAKE("Tanda terima", "TANDA TERIMA SERVICE", "Tanda-Terima"),

    /** Rincian biaya, pembayaran, dan garansi; dipakai saat selesai / diambil. */
    INVOICE("Nota", "NOTA SERVICE", "Nota")
}

/** Bentuk berkas keluaran. */
enum class ReceiptFormat(val label: String, val mimeType: String, val extension: String) {
    PDF("PDF", "application/pdf", "pdf"),
    IMAGE("Gambar", "image/png", "png")
}

/** Satu baris isi nota. Renderer hanya menggambar; semua teks sudah jadi di sini. */
sealed interface ReceiptRow {
    /** Label di kiri, nilai rata kanan (mis. "Total" -> "Rp 150.000"). */
    data class KeyValue(val label: String, val value: String, val bold: Boolean = false) : ReceiptRow

    /** Judul kecil diikuti teks panjang yang boleh turun beberapa baris. */
    data class Note(val label: String, val text: String) : ReceiptRow

    /** Paragraf biasa; [small] untuk syarat & ketentuan. */
    data class Paragraph(val text: String, val small: Boolean = false) : ReceiptRow

    data object Divider : ReceiptRow
}

data class ReceiptSection(val title: String?, val rows: List<ReceiptRow>)

/**
 * Isi nota yang sudah final dan tidak bergantung pada Android, sehingga bisa diuji.
 * [signatures] kosong = tanpa kotak tanda tangan.
 */
data class Receipt(
    val kind: ReceiptKind,
    val shopName: String,
    /** Alamat dan telepon toko, satu baris per entri (sudah tanpa baris kosong). */
    val shopContact: List<String>,
    val sections: List<ReceiptSection>,
    val signatures: List<String>,
    val footer: String?
) {
    val title: String get() = kind.title

    /** Semua teks pada nota, untuk pengujian ("tidak boleh memuat ..."). */
    fun allText(): String = buildString {
        append(shopName).append('\n')
        shopContact.forEach { append(it).append('\n') }
        sections.forEach { section ->
            section.title?.let { append(it).append('\n') }
            section.rows.forEach { row ->
                when (row) {
                    is ReceiptRow.KeyValue -> append(row.label).append(' ').append(row.value)
                    is ReceiptRow.Note -> append(row.label).append(' ').append(row.text)
                    is ReceiptRow.Paragraph -> append(row.text)
                    ReceiptRow.Divider -> Unit
                }
                append('\n')
            }
        }
        signatures.forEach { append(it).append('\n') }
        footer?.let { append(it) }
    }
}

/** Pilihan awal di dialog nota: nota rincian bila service sudah selesai, selain itu tanda terima. */
object ReceiptDefaults {
    fun kindFor(status: ServiceStatus): ReceiptKind = when (status) {
        ServiceStatus.DONE, ServiceStatus.PICKED_UP -> ReceiptKind.INVOICE
        else -> ReceiptKind.INTAKE
    }
}
