package id.nadaflash.app.domain.report

/** Format berkas laporan yang bisa diekspor. */
enum class ReportFormat(val extension: String, val mimeType: String, val label: String) {
    XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "Excel"),
    PDF("pdf", "application/pdf", "PDF")
}

/** Isi satu sel laporan. Cara menampilkannya ditentukan masing-masing pembuat berkas (PDF / Excel). */
sealed interface ReportCell {
    data class Text(val value: String) : ReportCell

    /** Rupiah utuh; boleh negatif. */
    data class Money(val rupiah: Long) : ReportCell

    data class Count(val value: Long) : ReportCell

    /** Persen biasa (60.0 = 60%); null bila tidak bisa dihitung. */
    data class Percent(val percent: Double?) : ReportCell

    /** Tanggal dan jam. */
    data class Moment(val epochMillis: Long) : ReportCell

    /** Tanggal saja. */
    data class Day(val epochMillis: Long) : ReportCell
}

enum class ColumnAlign { LEFT, RIGHT }

/**
 * Kolom tabel. [weight] adalah lebar relatif (dipakai PDF dan Excel). Kolom dengan [inPdf] false
 * hanya muncul di Excel karena PDF A4 tegak tidak muat terlalu banyak kolom.
 */
data class ReportColumn(
    val title: String,
    val align: ColumnAlign = ColumnAlign.LEFT,
    val weight: Float = 1f,
    val inPdf: Boolean = true
)

data class KeyValueRow(
    val label: String,
    val value: ReportCell,
    val emphasize: Boolean = false
)

sealed interface ReportBlock {
    val title: String

    /** Daftar "label ... nilai". */
    data class KeyValues(
        override val title: String,
        val rows: List<KeyValueRow>
    ) : ReportBlock

    /**
     * Tabel. [footer] (bila ada) sepanjang jumlah kolom. Tabel dengan [ownSheet] true diberi
     * lembar sendiri di Excel (bernama [sheetName]); yang lain ikut di lembar "Ringkasan".
     */
    data class Table(
        override val title: String,
        val columns: List<ReportColumn>,
        val rows: List<List<ReportCell>>,
        val footer: List<ReportCell>? = null,
        val ownSheet: Boolean = false,
        val sheetName: String = title
    ) : ReportBlock
}

/** Laporan siap digambar: satu model dipakai bersama oleh pembuat PDF dan Excel. */
data class ReportDocument(
    val shopName: String,
    val title: String,
    val periodLabel: String,
    val generatedAt: Long,
    val blocks: List<ReportBlock>
)
