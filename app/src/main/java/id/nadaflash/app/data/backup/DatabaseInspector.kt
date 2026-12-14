package id.nadaflash.app.data.backup

import android.content.Context
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import dagger.hilt.android.qualifiers.ApplicationContext
import id.nadaflash.app.data.local.NadaFlashDatabase
import id.nadaflash.app.domain.backup.BackupFormatException
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Isi ringkas sebuah berkas database Nada Flash.id. */
data class DatabaseInfo(
    val userVersion: Int,
    /** Sidik skema yang dicatat Room; null bila tabel master Room tidak ada. */
    val identityHash: String?,
    val customerCount: Long,
    val serviceCount: Long,
    val integrityOk: Boolean
)

/**
 * Membuka berkas database langsung dengan driver SQLite (tanpa Room) untuk dua keperluan:
 * membuat salinan utuh database yang sedang dipakai, dan memeriksa database dari cadangan
 * sebelum diizinkan menggantikan data yang ada.
 */
@Singleton
class DatabaseInspector @Inject constructor(
    @ApplicationContext private val context: Context
) {
    val liveDatabaseFile: File get() = context.getDatabasePath(NadaFlashDatabase.DATABASE_NAME)

    /**
     * Menyalin database yang sedang dipakai ke [target] sebagai satu berkas utuh dan konsisten
     * (VACUUM INTO). Aman dijalankan saat aplikasi aktif karena hanya membaca.
     */
    fun snapshotLive(target: File) {
        val live = liveDatabaseFile
        if (!live.exists()) throw BackupFormatException("Belum ada data yang bisa dicadangkan.")
        target.parentFile?.mkdirs()
        target.delete()
        BundledSQLiteDriver().open(live.absolutePath).use { connection ->
            connection.execSQL("VACUUM INTO '" + target.absolutePath.replace("'", "''") + "'")
        }
    }

    /**
     * Memeriksa [file]. Berkas yang bukan database, atau yang tidak punya tabel Nada Flash.id,
     * ditolak dengan [BackupFormatException]. [checkIntegrity] menjalankan pemeriksaan penuh
     * SQLite, yang dipakai untuk cadangan tetapi tidak perlu untuk database aktif.
     */
    fun inspect(file: File, checkIntegrity: Boolean): DatabaseInfo {
        return try {
            BundledSQLiteDriver().open(file.absolutePath).use { connection ->
                val integrityOk = !checkIntegrity || connection.queryText("PRAGMA integrity_check") == "ok"
                val version = connection.queryLong("PRAGMA user_version").toInt()
                val hash = try {
                    connection.queryText("SELECT identity_hash FROM room_master_table WHERE id = 42")
                } catch (e: Exception) {
                    null
                }
                DatabaseInfo(
                    userVersion = version,
                    identityHash = hash,
                    customerCount = connection.queryLong("SELECT COUNT(*) FROM customers"),
                    serviceCount = connection.queryLong("SELECT COUNT(*) FROM service_orders"),
                    integrityOk = integrityOk
                )
            }
        } catch (e: BackupFormatException) {
            throw e
        } catch (e: Exception) {
            throw BackupFormatException("Database di dalam cadangan rusak atau bukan milik Nada Flash.id.")
        }
    }

    /** Info database yang sedang dipakai, atau null bila belum ada atau tidak terbaca. */
    fun inspectLiveOrNull(): DatabaseInfo? {
        if (!liveDatabaseFile.exists()) return null
        return try {
            inspect(liveDatabaseFile, checkIntegrity = false)
        } catch (e: BackupFormatException) {
            null
        }
    }

    /** Membersihkan berkas bantu SQLite (-wal, -shm, -journal) yang tertinggal di samping [file]. */
    fun deleteSidecars(file: File) {
        for (suffix in listOf("-wal", "-shm", "-journal")) {
            File(file.path + suffix).delete()
        }
    }

    private fun SQLiteConnection.queryLong(sql: String): Long =
        prepare(sql).use { statement -> if (statement.step()) statement.getLong(0) else 0L }

    private fun SQLiteConnection.queryText(sql: String): String? =
        prepare(sql).use { statement ->
            if (statement.step() && !statement.isNull(0)) statement.getText(0) else null
        }
}
