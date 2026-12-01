package id.nadaflash.app.ui.common

import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val ID_LOCALE: Locale = Locale.forLanguageTag("id-ID")
private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", ID_LOCALE)
private val DATE_TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", ID_LOCALE)

/** Rupiah utuh dengan titik ribuan, mis. 1500000 -> "Rp 1.500.000". */
fun formatRupiah(amount: Long): String {
    val digits = NumberFormat.getIntegerInstance(ID_LOCALE).format(abs(amount))
    return if (amount < 0) "-Rp $digits" else "Rp $digits"
}

/** Tanggal untuk tampilan, mis. "30 Nov 2026" (zona waktu perangkat). */
fun formatDate(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    DATE_FORMAT.format(Instant.ofEpochMilli(epochMillis).atZone(zone))

/** Tanggal + jam untuk riwayat, mis. "30 Nov 2026, 17:30". */
fun formatDateTime(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    DATE_TIME_FORMAT.format(Instant.ofEpochMilli(epochMillis).atZone(zone))
