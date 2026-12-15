package id.nadaflash.app.domain.crash

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Teks laporan kerusakan: catatan teknis yang disimpan saat aplikasi tertutup sendiri, supaya
 * penyebabnya bisa dibaca tanpa komputer. Murni teks, tanpa Android, sehingga mudah diuji.
 */
object CrashReport {

    /** Batas panjang laporan agar mudah ditempel ke pesan. */
    const val MAX_CHARS = 12_000

    private const val TRUNCATED_MARK = "\n... laporan dipotong ..."

    private val TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    /** Keterangan perangkat dan versi aplikasi yang ikut dicatat. */
    data class Environment(
        val appVersionName: String,
        val appVersionCode: Long,
        val sdkInt: Int,
        val device: String
    )

    fun format(
        error: Throwable,
        threadName: String,
        atMillis: Long,
        environment: Environment,
        zone: ZoneId = ZoneId.systemDefault()
    ): String {
        val time = TIME_FORMAT.format(Instant.ofEpochMilli(atMillis).atZone(zone))
        val text = buildString {
            appendLine("Laporan kerusakan Nada Flash.id")
            appendLine("Waktu: $time")
            appendLine("Versi aplikasi: ${environment.appVersionName} (${environment.appVersionCode})")
            appendLine("Android: API ${environment.sdkInt}, ${environment.device}")
            appendLine("Thread: $threadName")
            appendLine()
            append(error.stackTraceToString().trimEnd())
        }
        return if (text.length <= MAX_CHARS) text else text.take(MAX_CHARS - TRUNCATED_MARK.length) + TRUNCATED_MARK
    }
}
