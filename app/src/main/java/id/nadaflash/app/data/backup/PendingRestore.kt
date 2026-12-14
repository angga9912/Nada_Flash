package id.nadaflash.app.data.backup

import id.nadaflash.app.domain.backup.BackupNames
import java.io.File
import java.io.IOException

/**
 * Menerapkan pemulihan saat aplikasi baru dimulai, SEBELUM database dibuka.
 *
 * Menukar berkas database yang sedang terbuka itu berbahaya, jadi pemulihan dibagi dua:
 * cadangan diekstrak dan diperiksa ke folder sementara (staging) saat pengguna memilihnya,
 * lalu setelah pengguna menyetujui dan aplikasi ditutup, peluncuran berikutnya memindahkan
 * berkas itu ke tempatnya. Data lama dipindahkan ke folder undo dan dikembalikan bila ada
 * langkah yang gagal, sehingga data tidak pernah hilang separuh jalan.
 */
class PendingRestore(
    private val filesDir: File,
    private val databaseFile: File
) {
    enum class Outcome { NOTHING, APPLIED, FAILED }

    val stagingDir: File get() = File(filesDir, STAGING)
    private val undoDir: File get() = File(filesDir, UNDO)

    fun markReady() {
        stagingDir.mkdirs()
        File(stagingDir, READY).writeText("ready")
    }

    fun isReady(): Boolean = File(stagingDir, READY).exists()

    /** Membuang hasil ekstrak yang belum disetujui; yang sudah disetujui dibiarkan. */
    fun discardUnconfirmed() {
        if (!isReady()) stagingDir.deleteRecursively()
    }

    fun discard() {
        stagingDir.deleteRecursively()
    }

    fun applyIfReady(): Outcome {
        recoverInterrupted()
        if (!stagingDir.exists()) return Outcome.NOTHING
        if (!isReady()) {
            stagingDir.deleteRecursively()
            return Outcome.NOTHING
        }
        val stagedDatabase = File(stagingDir, BackupNames.STAGED_DATABASE)
        if (!stagedDatabase.isFile) {
            stagingDir.deleteRecursively()
            return Outcome.FAILED
        }
        return try {
            swap(stagedDatabase)
            Outcome.APPLIED
        } catch (e: Exception) {
            try {
                rollback()
            } catch (rollbackError: Exception) {
                // Tidak ada yang bisa dilakukan lagi; folder undo dibiarkan agar data lama bisa diselamatkan.
            }
            stagingDir.deleteRecursively()
            Outcome.FAILED
        }
    }

    private fun swap(stagedDatabase: File) {
        undoDir.deleteRecursively()
        val undoDb = File(undoDir, UNDO_DB)
        undoDb.mkdirs()
        databaseFile.parentFile?.mkdirs()

        for (live in liveDatabaseFiles()) {
            if (live.exists()) move(live, File(undoDb, live.name))
        }

        val photos = File(filesDir, BackupNames.PHOTOS_DIR)
        val stagedPhotos = File(stagingDir, BackupNames.PHOTOS_DIR)
        val replacePhotos = stagedPhotos.isDirectory
        if (replacePhotos && photos.exists()) move(photos, File(undoDir, BackupNames.PHOTOS_DIR))

        move(stagedDatabase, databaseFile)
        if (replacePhotos) move(stagedPhotos, photos)

        undoDir.deleteRecursively()
        stagingDir.deleteRecursively()
    }

    /** Mengembalikan data lama dari folder undo; hanya menyentuh berkas yang ada cadangannya. */
    private fun rollback() {
        if (!undoDir.exists()) return
        val dbDir = databaseFile.parentFile
        File(undoDir, UNDO_DB).listFiles()?.forEach { saved ->
            val target = File(dbDir, saved.name)
            target.delete()
            move(saved, target)
        }
        val undoPhotos = File(undoDir, BackupNames.PHOTOS_DIR)
        if (undoPhotos.exists()) {
            val photos = File(filesDir, BackupNames.PHOTOS_DIR)
            photos.deleteRecursively()
            move(undoPhotos, photos)
        }
        undoDir.deleteRecursively()
    }

    /** Sisa dari penerapan yang terputus (mis. HP mati): kembalikan data lama bila database hilang. */
    private fun recoverInterrupted() {
        if (!undoDir.exists()) return
        if (databaseFile.exists()) undoDir.deleteRecursively() else rollback()
    }

    private fun liveDatabaseFiles(): List<File> {
        val dir = databaseFile.parentFile ?: return listOf(databaseFile)
        return listOf(
            databaseFile,
            File(dir, databaseFile.name + "-wal"),
            File(dir, databaseFile.name + "-shm"),
            File(dir, databaseFile.name + "-journal")
        )
    }

    private fun move(from: File, to: File) {
        to.parentFile?.mkdirs()
        if (from.renameTo(to)) return
        from.copyRecursively(to, overwrite = true)
        if (!from.deleteRecursively()) throw IOException("Gagal memindahkan ${from.name}")
    }

    companion object {
        const val STAGING = "restore_staging"
        const val UNDO = "restore_undo"
        const val READY = "READY"
        private const val UNDO_DB = "db"
    }
}
