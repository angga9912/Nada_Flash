package id.nadaflash.app.domain.backup

/** Berkas cadangan tidak utuh, bukan milik aplikasi ini, atau tidak cocok dengan versi aplikasi. */
class BackupFormatException(message: String) : Exception(message)

/**
 * Ringkasan isi berkas cadangan, disimpan sebagai teks `kunci=nilai` per baris di dalam zip
 * (manifest.txt). Teks biasa dipilih supaya mudah dibaca manusia dan diuji tanpa Android.
 */
data class BackupManifest(
    val formatVersion: Int,
    val appId: String,
    val appVersionName: String,
    /** Waktu cadangan dibuat, epoch ms UTC. */
    val createdAt: Long,
    val dbVersion: Int,
    val identityHash: String?,
    val customerCount: Long,
    val serviceCount: Long,
    val photoCount: Int,
    /** False bila cadangan hanya berisi database; pemulihan lalu membiarkan foto yang ada. */
    val includesPhotos: Boolean = true
) {
    fun serialize(): String = buildString {
        append("format=").append(formatVersion).append('\n')
        append("app=").append(appId).append('\n')
        append("appVersion=").append(appVersionName.replace('\n', ' ')).append('\n')
        append("createdAt=").append(createdAt).append('\n')
        append("dbVersion=").append(dbVersion).append('\n')
        append("identityHash=").append(identityHash.orEmpty()).append('\n')
        append("customers=").append(customerCount).append('\n')
        append("services=").append(serviceCount).append('\n')
        append("photos=").append(photoCount).append('\n')
        append("includesPhotos=").append(includesPhotos).append('\n')
    }

    companion object {
        const val FORMAT_VERSION = 1

        /**
         * Membaca manifest; null bila bukan manifest yang sah (kunci wajib hilang atau angkanya
         * rusak). Kunci tak dikenal dan baris kosong diabaikan agar format bisa bertambah.
         */
        fun parse(text: String): BackupManifest? {
            val values = HashMap<String, String>()
            for (raw in text.lineSequence()) {
                val line = raw.trim()
                if (line.isEmpty() || line.startsWith("#")) continue
                val index = line.indexOf('=')
                if (index <= 0) continue
                values[line.substring(0, index).trim()] = line.substring(index + 1).trim()
            }

            val format = values["format"]?.toIntOrNull() ?: return null
            val appId = values["app"]?.takeIf { it.isNotEmpty() } ?: return null
            val createdAt = values["createdAt"]?.toLongOrNull() ?: return null
            val dbVersion = values["dbVersion"]?.toIntOrNull() ?: return null
            return BackupManifest(
                formatVersion = format,
                appId = appId,
                appVersionName = values["appVersion"].orEmpty(),
                createdAt = createdAt,
                dbVersion = dbVersion,
                identityHash = values["identityHash"]?.takeIf { it.isNotEmpty() },
                customerCount = values["customers"]?.toLongOrNull() ?: 0L,
                serviceCount = values["services"]?.toLongOrNull() ?: 0L,
                photoCount = values["photos"]?.toIntOrNull() ?: 0,
                includesPhotos = values["includesPhotos"]?.toBooleanStrictOrNull() ?: true
            )
        }
    }
}

/**
 * Aturan apakah cadangan boleh dipulihkan ke aplikasi yang sedang berjalan. Cadangan dari
 * skema lama diterima karena Room memigrasikannya saat dibuka; skema yang lebih baru atau yang
 * strukturnya berbeda pada versi yang sama ditolak sebelum menyentuh data yang ada.
 */
object BackupCompatibility {

    const val MESSAGE_NOT_BACKUP = "Berkas ini bukan cadangan Nada Flash.id."
    const val MESSAGE_TOO_NEW = "Cadangan ini dibuat oleh versi aplikasi yang lebih baru. Perbarui aplikasi dulu."
    const val MESSAGE_MISMATCH = "Struktur data cadangan tidak cocok dengan aplikasi ini."

    /**
     * @param backupDbVersion versi skema database di dalam cadangan
     * @param currentDbVersion versi skema database aplikasi sekarang; null bila belum diketahui
     * @return null bila boleh dipulihkan, atau kalimat alasan penolakan
     */
    fun rejectionReason(
        manifest: BackupManifest,
        currentAppId: String,
        backupDbVersion: Int,
        backupIdentityHash: String?,
        currentDbVersion: Int?,
        currentIdentityHash: String?
    ): String? {
        if (manifest.appId != currentAppId) return MESSAGE_NOT_BACKUP
        if (manifest.formatVersion > BackupManifest.FORMAT_VERSION) return MESSAGE_TOO_NEW
        if (currentDbVersion == null) return null
        if (backupDbVersion > currentDbVersion) return MESSAGE_TOO_NEW
        if (backupDbVersion == currentDbVersion &&
            backupIdentityHash != null &&
            currentIdentityHash != null &&
            backupIdentityHash != currentIdentityHash
        ) {
            return MESSAGE_MISMATCH
        }
        return null
    }
}
