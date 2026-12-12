package id.nadaflash.app.domain.report

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

/** Pilihan cepat periode pada layar Laporan. */
enum class ReportPreset(val label: String) {
    TODAY("Hari ini"),
    LAST_7_DAYS("7 hari"),
    THIS_MONTH("Bulan ini"),
    LAST_MONTH("Bulan lalu"),
    THIS_YEAR("Tahun ini"),
    CUSTOM("Pilih tanggal")
}

/**
 * Periode laporan dari [startDate] sampai [endDate] (keduanya TERMASUK), menurut zona waktu
 * perangkat. Query memakai [fromMillis] (awal hari pertama) dan [toMillis] (awal hari setelah
 * hari terakhir; tidak termasuk).
 */
data class ReportRange(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val zone: ZoneId = ZoneId.systemDefault()
) {
    init {
        require(!endDate.isBefore(startDate)) { "Tanggal akhir tidak boleh sebelum tanggal awal." }
    }

    val fromMillis: Long get() = startDate.atStartOfDay(zone).toInstant().toEpochMilli()
    val toMillis: Long get() = endDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val dayCount: Long get() = ChronoUnit.DAYS.between(startDate, endDate) + 1
    val isSingleDay: Boolean get() = startDate == endDate
}

object ReportRanges {

    fun todayAt(now: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()

    /**
     * Periode untuk [preset]. "Bulan ini" dan "Tahun ini" berakhir HARI INI (bukan akhir bulan/tahun)
     * supaya grafik tidak berisi deretan hari kosong di masa depan. [custom] dipakai bila preset CUSTOM;
     * bila belum dipilih, awal bulan sampai hari ini.
     */
    fun forPreset(
        preset: ReportPreset,
        today: LocalDate,
        zone: ZoneId,
        custom: ReportRange? = null
    ): ReportRange = when (preset) {
        ReportPreset.TODAY -> ReportRange(today, today, zone)
        ReportPreset.LAST_7_DAYS -> ReportRange(today.minusDays(6), today, zone)
        ReportPreset.THIS_MONTH -> ReportRange(today.withDayOfMonth(1), today, zone)
        ReportPreset.LAST_MONTH -> {
            val first = today.withDayOfMonth(1).minusMonths(1)
            ReportRange(first, first.withDayOfMonth(first.lengthOfMonth()), zone)
        }
        ReportPreset.THIS_YEAR -> ReportRange(today.withDayOfYear(1), today, zone)
        ReportPreset.CUSTOM -> custom?.copy(zone = zone) ?: ReportRange(today.withDayOfMonth(1), today, zone)
    }

    /** Date picker Material memakai tengah malam UTC untuk tanggal yang dipilih. */
    fun dateFromPickerMillis(pickerMillis: Long): LocalDate =
        Instant.ofEpochMilli(pickerMillis).atZone(ZoneOffset.UTC).toLocalDate()

    fun toPickerMillis(date: LocalDate): Long =
        date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    /** Rentang bebas; bila tanggal terbalik, keduanya ditukar. */
    fun between(first: LocalDate, second: LocalDate, zone: ZoneId): ReportRange =
        if (second.isBefore(first)) ReportRange(second, first, zone) else ReportRange(first, second, zone)
}
