package id.nadaflash.app.domain.util

import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Jembatan antara DatePicker Material 3 dan waktu simpan aplikasi (epoch ms).
 *
 * DatePicker mengembalikan tengah malam UTC dari tanggal yang dipilih, bukan tengah malam
 * zona waktu perangkat. Tanpa konversi, tanggal bisa bergeser sehari di zona seperti WIB (UTC+7).
 */
object DateInput {

    /** Tanggal terpilih (tengah malam UTC) -> akhir hari itu (23:59) di zona waktu perangkat. */
    fun endOfDayMillis(pickerMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        val date = Instant.ofEpochMilli(pickerMillis).atZone(ZoneOffset.UTC).toLocalDate()
        return date.atTime(23, 59).atZone(zone).toInstant().toEpochMilli()
    }

    /** Kebalikannya: waktu simpan -> nilai awal DatePicker (tengah malam UTC tanggal lokalnya). */
    fun toPickerMillis(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        val date = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
        return date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }

    /**
     * Tanggal terpilih di DatePicker dengan jam-menit dari [timeSource] (zona perangkat).
     * Dipakai untuk pembayaran yang dicatat bertanggal mundur: tanggalnya dari pemilik,
     * jamnya jam saat dicatat.
     */
    fun atTimeOf(pickerMillis: Long, timeSource: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        val date = Instant.ofEpochMilli(pickerMillis).atZone(ZoneOffset.UTC).toLocalDate()
        val time = Instant.ofEpochMilli(timeSource).atZone(zone).toLocalTime()
        return date.atTime(time).atZone(zone).toInstant().toEpochMilli()
    }
}
