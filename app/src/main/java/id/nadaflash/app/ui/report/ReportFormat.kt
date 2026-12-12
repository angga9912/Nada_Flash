package id.nadaflash.app.ui.report

import id.nadaflash.app.domain.report.BucketGranularity
import id.nadaflash.app.domain.report.ReportRange
import id.nadaflash.app.ui.common.formatDate
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ID_LOCALE: Locale = Locale.forLanguageTag("id-ID")
private val DAY_LABEL: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", ID_LOCALE)
private val MONTH_LABEL: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM yyyy", ID_LOCALE)

/** "13 Des 2026" untuk satu hari, atau "1 Des 2026 – 13 Des 2026" untuk rentang. */
internal fun formatRange(range: ReportRange): String {
    val start = formatDate(range.fromMillis, range.zone)
    return if (range.isSingleDay) start else "$start – ${formatDate(range.toMillis - 1, range.zone)}"
}

/** Label sumbu grafik: tanggal untuk batang harian, bulan dan tahun untuk batang bulanan. */
internal fun formatBucketLabel(date: LocalDate, granularity: BucketGranularity): String =
    when (granularity) {
        BucketGranularity.DAY -> DAY_LABEL.format(date)
        BucketGranularity.MONTH -> MONTH_LABEL.format(date)
    }

/** "60,0%" atau "-" bila tidak ada omzet. */
internal fun formatMargin(percent: Double?): String =
    if (percent == null) "-" else String.format(ID_LOCALE, "%.1f%%", percent)
