package id.nadaflash.app.domain.report

import java.time.format.DateTimeFormatter

/** Penamaan berkas laporan yang aman dipakai di semua aplikasi pembagi. */
object ReportFiles {

    /** Contoh: "Laporan_20261201-20261213.xlsx", atau "Laporan_20261213.pdf" untuk satu hari. */
    fun fileName(range: ReportRange, format: ReportFormat): String {
        val start = DateTimeFormatter.BASIC_ISO_DATE.format(range.startDate)
        val period = if (range.isSingleDay) start else "$start-${DateTimeFormatter.BASIC_ISO_DATE.format(range.endDate)}"
        return "Laporan_$period.${format.extension}"
    }
}
