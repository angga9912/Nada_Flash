package id.nadaflash.app.domain.backup

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Nama berkas dan nama entri di dalam zip cadangan, plus pemeriksaan keamanan nama entri. */
object BackupNames {

    const val MANIFEST_ENTRY = "manifest.txt"
    const val DATABASE_ENTRY = "database/nada_flash.db"
    const val PHOTO_PREFIX = "photos/"

    /** Nama berkas database dan folder foto setelah diekstrak ke folder kerja pemulihan. */
    const val STAGED_DATABASE = "nada_flash.db"
    const val PHOTOS_DIR = "photos"

    private val fileStamp = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")
    private val safeName = Regex("^[A-Za-z0-9][A-Za-z0-9._-]*$")

    /** Contoh: NadaFlash_Cadangan_20261214_0920.zip */
    fun fileName(createdAt: Long, zone: ZoneId): String =
        "NadaFlash_Cadangan_" + fileStamp.format(Instant.ofEpochMilli(createdAt).atZone(zone)) + ".zip"

    /**
     * Nama foto yang boleh ditulis ke penyimpanan: hanya huruf, angka, titik, minus, dan garis
     * bawah, tanpa pemisah folder dan tanpa "..", sehingga entri zip tidak bisa keluar dari folder.
     */
    fun isSafePhotoName(name: String): Boolean = safeName.matches(name) && !name.contains("..")

    fun photoEntry(fileName: String): String = PHOTO_PREFIX + fileName

    /** Nama berkas foto dari nama entri zip; null bila bukan foto atau namanya tidak aman. */
    fun photoFileNameOrNull(entryName: String): String? {
        if (!entryName.startsWith(PHOTO_PREFIX)) return null
        val name = entryName.removePrefix(PHOTO_PREFIX)
        return name.takeIf { isSafePhotoName(it) }
    }

    /** Ukuran berkas dalam bahasa Indonesia, mis. "1,5 MB". Tanpa Locale agar hasilnya selalu sama. */
    fun formatSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val units = arrayOf("KB", "MB", "GB")
        var value = bytes.toDouble()
        var unit = -1
        while (value >= 1024.0 && unit < units.size - 1) {
            value /= 1024.0
            unit++
        }
        val tenths = Math.round(value * 10.0)
        return "${tenths / 10},${tenths % 10} ${units[unit]}"
    }
}
