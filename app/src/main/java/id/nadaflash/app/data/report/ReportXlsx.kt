package id.nadaflash.app.data.report

import id.nadaflash.app.domain.report.ReportBlock
import id.nadaflash.app.domain.report.ReportCell
import id.nadaflash.app.domain.report.ReportColumn
import id.nadaflash.app.domain.report.ReportDocument
import id.nadaflash.app.ui.common.formatDateTime
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** Mengubah [ReportDocument] menjadi lembar-lembar Excel. */
internal object ReportXlsx {

    const val SUMMARY_SHEET = "Ringkasan"
    private const val FIRST_COLUMN_WIDTH = 34
    private const val OTHER_COLUMN_WIDTH = 18
    private const val WIDTH_PER_WEIGHT = 12f
    private const val MIN_COLUMN_WIDTH = 10

    fun toSheets(document: ReportDocument, zone: ZoneId): List<XlsxSheet> {
        val summary = mutableListOf<List<XlsxCell>>()
        summary.add(listOf(XlsxCell.Str(document.shopName, XlsxStyle.TITLE)))
        summary.add(listOf(XlsxCell.Str(document.title, XlsxStyle.BOLD)))
        summary.add(listOf(XlsxCell.Str("Periode: ${document.periodLabel}")))
        summary.add(listOf(XlsxCell.Str("Dibuat: ${formatDateTime(document.generatedAt, zone)}")))
        summary.add(emptyList())

        val ownSheets = mutableListOf<XlsxSheet>()
        var columnCount = 2

        for (block in document.blocks) {
            when (block) {
                is ReportBlock.KeyValues -> {
                    summary.add(listOf(XlsxCell.Str(block.title, XlsxStyle.BOLD)))
                    for (row in block.rows) {
                        summary.add(
                            listOf(
                                XlsxCell.Str(row.label, if (row.emphasize) XlsxStyle.BOLD else XlsxStyle.DEFAULT),
                                cell(row.value, row.emphasize, zone)
                            )
                        )
                    }
                    summary.add(emptyList())
                }
                is ReportBlock.Table -> {
                    if (block.ownSheet) {
                        ownSheets.add(tableSheet(block, zone))
                    } else {
                        columnCount = maxOf(columnCount, block.columns.size)
                        summary.add(listOf(XlsxCell.Str(block.title, XlsxStyle.BOLD)))
                        summary.add(headerRow(block.columns))
                        block.rows.forEach { row -> summary.add(row.map { cell(it, false, zone) }) }
                        block.footer?.let { footer -> summary.add(footer.map { cell(it, true, zone) }) }
                        summary.add(emptyList())
                    }
                }
            }
        }

        val widths = listOf(FIRST_COLUMN_WIDTH) + List(columnCount - 1) { OTHER_COLUMN_WIDTH }
        return listOf(XlsxSheet(SUMMARY_SHEET, summary, widths)) + ownSheets
    }

    private fun tableSheet(table: ReportBlock.Table, zone: ZoneId): XlsxSheet {
        val rows = mutableListOf<List<XlsxCell>>()
        rows.add(headerRow(table.columns))
        table.rows.forEach { row -> rows.add(row.map { cell(it, false, zone) }) }
        table.footer?.let { footer -> rows.add(footer.map { cell(it, true, zone) }) }
        val widths = table.columns.map { (it.weight * WIDTH_PER_WEIGHT).roundToInt().coerceAtLeast(MIN_COLUMN_WIDTH) }
        return XlsxSheet(table.sheetName, rows, widths, freezeHeader = true)
    }

    private fun headerRow(columns: List<ReportColumn>): List<XlsxCell> =
        columns.map { XlsxCell.Str(it.title, XlsxStyle.HEADER) }

    internal fun cell(cell: ReportCell, bold: Boolean, zone: ZoneId): XlsxCell = when (cell) {
        is ReportCell.Text ->
            if (cell.value.isEmpty()) XlsxCell.Blank
            else XlsxCell.Str(cell.value, if (bold) XlsxStyle.BOLD else XlsxStyle.DEFAULT)
        is ReportCell.Money ->
            XlsxCell.integer(cell.rupiah, if (bold) XlsxStyle.MONEY_BOLD else XlsxStyle.MONEY)
        is ReportCell.Count ->
            XlsxCell.integer(cell.value, if (bold) XlsxStyle.BOLD else XlsxStyle.DEFAULT)
        is ReportCell.Percent ->
            cell.percent?.let { XlsxCell.decimal(it / 100.0, XlsxStyle.PERCENT) } ?: XlsxCell.Str("-")
        is ReportCell.Moment ->
            XlsxCell.decimal(excelSerial(cell.epochMillis, zone), XlsxStyle.DATE_TIME)
        is ReportCell.Day ->
            XlsxCell.integer(excelDay(cell.epochMillis, zone), XlsxStyle.DATE)
    }

    private val EXCEL_EPOCH: LocalDate = LocalDate.of(1899, 12, 30)

    /** Nomor hari Excel (1 Jan 1970 = 25569) untuk tanggal lokal pada [epochMillis]. */
    fun excelDay(epochMillis: Long, zone: ZoneId): Long =
        ChronoUnit.DAYS.between(EXCEL_EPOCH, Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate())

    /** Nomor hari Excel + pecahan hari untuk jam lokal. */
    fun excelSerial(epochMillis: Long, zone: ZoneId): Double {
        val local = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDateTime()
        val days = ChronoUnit.DAYS.between(EXCEL_EPOCH, local.toLocalDate())
        return days + local.toLocalTime().toNanoOfDay() / NANOS_PER_DAY
    }

    private const val NANOS_PER_DAY = 86_400_000_000_000.0
}
