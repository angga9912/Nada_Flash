package id.nadaflash.app.data.report

import id.nadaflash.app.domain.report.ReportCell
import id.nadaflash.app.ui.common.formatDate
import id.nadaflash.app.ui.common.formatDateTime
import id.nadaflash.app.ui.common.formatRupiah
import java.time.ZoneId
import java.util.Locale

/** Teks sel laporan untuk PDF (Excel menyimpan angka dan tanggal asli, bukan teks). */
internal object ReportCellFormat {

    private val ID_LOCALE: Locale = Locale.forLanguageTag("id-ID")

    fun text(cell: ReportCell, zone: ZoneId): String = when (cell) {
        is ReportCell.Text -> cell.value
        is ReportCell.Money -> formatRupiah(cell.rupiah)
        is ReportCell.Count -> cell.value.toString()
        is ReportCell.Percent -> cell.percent?.let { String.format(ID_LOCALE, "%.1f%%", it) } ?: "-"
        is ReportCell.Moment -> formatDateTime(cell.epochMillis, zone)
        is ReportCell.Day -> formatDate(cell.epochMillis, zone)
    }
}
