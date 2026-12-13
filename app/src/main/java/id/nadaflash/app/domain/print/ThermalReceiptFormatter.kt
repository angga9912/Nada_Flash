package id.nadaflash.app.domain.print

import id.nadaflash.app.domain.receipt.Receipt
import id.nadaflash.app.domain.receipt.ReceiptRow

/**
 * Mengubah [Receipt] (isi nota yang sama dengan PDF dan gambar) menjadi baris teks untuk printer
 * thermal. Semua baris dijamin tidak lebih lebar dari kolom kertas, dan hanya berisi ASCII.
 */
object ThermalReceiptFormatter {

    fun format(receipt: Receipt, paper: ThermalPaper): List<ThermalLine> {
        val width = paper.columns
        val out = mutableListOf<ThermalLine>()

        fun add(text: String, bold: Boolean = false, large: Boolean = false) {
            out.add(ThermalLine(text.trimEnd(), bold, large))
        }

        fun addCentered(text: String, bold: Boolean = false, large: Boolean = false) {
            ThermalText.wrap(clean(text), width).forEach { add(ThermalText.center(it, width), bold, large) }
        }

        val sink: (String, Boolean, Boolean) -> Unit = { text, bold, large -> add(text, bold, large) }

        // Kepala: nama toko, alamat, dan telepon.
        addCentered(receipt.shopName, bold = true, large = true)
        receipt.shopContact.forEach { addCentered(it) }
        add(ThermalText.rule(width))
        addCentered(receipt.title, bold = true)
        add(ThermalText.rule(width))

        // Isi nota.
        receipt.sections.forEachIndexed { index, section ->
            if (index > 0) add("")
            section.title?.let { title ->
                ThermalText.wrap(clean(title).uppercase(), width).forEach { add(it, bold = true) }
            }
            section.rows.forEach { row -> addRow(row, width, sink) }
        }

        // Kotak tanda tangan.
        if (receipt.signatures.isNotEmpty()) {
            add("")
            addSignatures(receipt.signatures.map { clean(it) }, width, sink)
        }

        receipt.footer?.let { footer ->
            add("")
            add(ThermalText.rule(width))
            addCentered(footer)
        }
        return out
    }

    /** Halaman uji: memastikan sambungan jalan dan jumlah kolom sesuai lebar kertas. */
    fun testPage(paper: ThermalPaper, printerName: String): List<ThermalLine> {
        val width = paper.columns
        val ruler = buildString {
            for (i in 1..width) append(if (i % 10 == 0) (i / 10) % 10 else i % 10)
        }
        val lines = mutableListOf<ThermalLine>()
        ThermalText.wrap("Nada Flash.id", width).forEach {
            lines.add(ThermalLine(ThermalText.center(it, width).trimEnd(), bold = true, large = true))
        }
        lines.add(ThermalLine(ThermalText.center("TES CETAK", width).trimEnd(), bold = true))
        lines.add(ThermalLine(ThermalText.rule(width)))
        ThermalText.wrap(clean("Printer: $printerName"), width).forEach { lines.add(ThermalLine(it)) }
        lines.add(ThermalLine("Kertas: ${paper.label} (${paper.columns} kolom)"))
        lines.add(ThermalLine(ruler))
        lines.add(ThermalLine(ThermalText.rule(width)))
        ThermalText.wrap("Jika angka di atas terbaca penuh satu baris, printer sudah siap dipakai.", width)
            .forEach { lines.add(ThermalLine(it)) }
        return lines
    }

    // ------------------------------------------------------------------ baris dan tanda tangan

    private fun addRow(row: ReceiptRow, width: Int, add: (String, Boolean, Boolean) -> Unit) {
        when (row) {
            is ReceiptRow.KeyValue ->
                ThermalText.keyValue(clean(row.label), clean(row.value), width)
                    .forEach { add(it, row.bold, false) }

            is ReceiptRow.Note -> {
                add(clean(row.label) + ":", false, false)
                ThermalText.wrap(clean(row.text), width).forEach { add(it, false, false) }
            }

            is ReceiptRow.Paragraph ->
                ThermalText.wrap(clean(row.text), width).forEach { add(it, false, false) }

            ReceiptRow.Divider -> add(ThermalText.rule(width), false, false)
        }
    }

    /** Nama di atas, tiga baris kosong untuk tanda tangan, lalu garis di bawah tiap nama. */
    private fun addSignatures(names: List<String>, width: Int, add: (String, Boolean, Boolean) -> Unit) {
        val columnWidth = width / names.size
        if (columnWidth < 8) {
            names.forEach { add(it, false, false) }
            return
        }
        add(names.joinToString("") { ThermalText.center(it.take(columnWidth - 1), columnWidth).padEnd(columnWidth) }, false, false)
        repeat(3) { add("", false, false) }
        val underline = "_".repeat(columnWidth - 4)
        add(names.joinToString("") { ThermalText.center(underline, columnWidth).padEnd(columnWidth) }, false, false)
    }

    private fun clean(text: String): String = ThermalText.sanitize(text).trim()
}
