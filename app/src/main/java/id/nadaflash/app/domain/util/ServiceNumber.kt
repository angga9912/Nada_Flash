package id.nadaflash.app.domain.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Format nomor service: SRV-yyyyMMdd-NNN, contoh SRV-20261130-001.
 *
 * Urutan (NNN) di-reset tiap hari. Penghitungnya disimpan di tabel number_sequences
 * dengan kunci [prefixFor] sehingga nomor TIDAK terpakai ulang walau service dihapus.
 * Lebih dari 999 service/hari tetap aman: angka sekadar bertambah panjang (SRV-...-1000).
 *
 * java.time sudah tersedia native di minSdk 26, jadi tidak perlu desugaring.
 */
object ServiceNumber {
    private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd")

    /** Kunci harian, mis. "SRV-20261130". Dihitung berdasarkan zona waktu perangkat. */
    fun prefixFor(timeMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        "SRV-" + Instant.ofEpochMilli(timeMillis).atZone(zone).toLocalDate().format(DATE_FORMAT)

    /** Gabungkan kunci harian dan urutan menjadi nomor lengkap. */
    fun format(prefix: String, sequence: Int): String =
        "$prefix-${sequence.toString().padStart(3, '0')}"
}
