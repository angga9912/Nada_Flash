package id.nadaflash.app.data.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import dagger.hilt.android.qualifiers.ApplicationContext
import id.nadaflash.app.domain.backup.BackupCompatibility
import id.nadaflash.app.domain.backup.BackupFormatException
import id.nadaflash.app.domain.backup.BackupManifest
import id.nadaflash.app.domain.backup.BackupNames
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** Hasil membuat cadangan, untuk ditampilkan ke pengguna. */
data class BackupResult(val photoCount: Int, val bytes: Long, val includesPhotos: Boolean)

/** Ringkasan cadangan yang sudah diperiksa dan menunggu persetujuan pengguna. */
data class RestorePreview(
    val createdAt: Long,
    val customerCount: Long,
    val serviceCount: Long,
    val photoCount: Int,
    val includesPhotos: Boolean
)

/**
 * Membuat cadangan ke lokasi yang dipilih pengguna dan menyiapkan pemulihan darinya.
 * Pemulihan sendiri baru dijalankan saat aplikasi dimulai lagi (lihat [PendingRestore]).
 */
@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val inspector: DatabaseInspector,
    private val preferences: BackupPreferences
) {
    private val photosDir: File get() = File(context.filesDir, BackupNames.PHOTOS_DIR)

    private val pendingRestore: PendingRestore
        get() = PendingRestore(context.filesDir, inspector.liveDatabaseFile)

    /**
     * Menulis database dan, bila [includePhotos], semua foto ke [destination] (alamat dari
     * pemilih berkas). Bila gagal atau dibatalkan, berkas tujuan yang setengah jadi dihapus.
     */
    suspend fun createBackup(
        destination: Uri,
        includePhotos: Boolean,
        onProgress: (done: Int, total: Int) -> Unit
    ): BackupResult = withContext(Dispatchers.IO) {
        val workDir = File(context.cacheDir, WORK_DIR)
        workDir.deleteRecursively()
        workDir.mkdirs()
        val snapshot = File(workDir, "snapshot.db")
        try {
            inspector.snapshotLive(snapshot)
            val info = inspector.inspect(snapshot, checkIntegrity = false)

            val photos = if (includePhotos) {
                photosDir.listFiles { file -> file.isFile && BackupNames.isSafePhotoName(file.name) }
                    ?.sortedBy { it.name }
                    .orEmpty()
            } else {
                emptyList()
            }
            val createdAt = System.currentTimeMillis()
            val manifest = BackupManifest(
                formatVersion = BackupManifest.FORMAT_VERSION,
                appId = context.packageName,
                appVersionName = appVersionName(),
                createdAt = createdAt,
                dbVersion = info.userVersion,
                identityHash = info.identityHash,
                customerCount = info.customerCount,
                serviceCount = info.serviceCount,
                photoCount = photos.size,
                includesPhotos = includePhotos
            )

            val output = context.contentResolver.openOutputStream(destination, "wt")
                ?: throw BackupFormatException("Tidak bisa menulis ke lokasi yang dipilih.")
            val written = output.use { BackupArchive.write(it, manifest, snapshot, photos, onProgress) }

            preferences.markBackupDone(createdAt)
            BackupResult(written.photoCount, written.totalBytes, includePhotos)
        } catch (e: Exception) {
            // Berkas tujuan sudah dibuat oleh pemilih berkas; jangan tinggalkan cadangan yang rusak.
            runCatching { DocumentsContract.deleteDocument(context.contentResolver, destination) }
            if (e is CancellationException || e is BackupFormatException) throw e
            throw BackupFormatException("Gagal membuat cadangan: ${e.message ?: "tidak diketahui"}.")
        } finally {
            workDir.deleteRecursively()
        }
    }

    /**
     * Mengekstrak dan memeriksa cadangan dari [source] ke folder sementara. Tidak ada data yang
     * berubah sampai [confirmRestore] dipanggil dan aplikasi dimulai ulang.
     * @throws BackupFormatException bila berkasnya bukan cadangan yang sah atau tidak cocok
     */
    suspend fun prepareRestore(source: Uri): RestorePreview = withContext(Dispatchers.IO) {
        val pending = pendingRestore
        pending.discard()
        val staging = pending.stagingDir
        try {
            val input = context.contentResolver.openInputStream(source)
                ?: throw BackupFormatException("Berkas tidak bisa dibaca.")
            val extracted = try {
                input.use { BackupArchive.extract(it, staging) }
            } catch (e: IOException) {
                throw BackupFormatException("Berkas cadangan rusak atau terpotong.")
            }
            inspector.deleteSidecars(extracted.database)

            val info = inspector.inspect(extracted.database, checkIntegrity = true)
            if (!info.integrityOk) throw BackupFormatException("Database di dalam cadangan rusak.")
            inspector.deleteSidecars(extracted.database)

            val current = inspector.inspectLiveOrNull()
            val reason = BackupCompatibility.rejectionReason(
                manifest = extracted.manifest,
                currentAppId = context.packageName,
                backupDbVersion = info.userVersion,
                backupIdentityHash = info.identityHash,
                currentDbVersion = current?.userVersion,
                currentIdentityHash = current?.identityHash
            )
            if (reason != null) throw BackupFormatException(reason)

            RestorePreview(
                createdAt = extracted.manifest.createdAt,
                customerCount = info.customerCount,
                serviceCount = info.serviceCount,
                photoCount = extracted.photoCount,
                includesPhotos = extracted.manifest.includesPhotos
            )
        } catch (e: Exception) {
            pending.discard()
            if (e is CancellationException || e is BackupFormatException) throw e
            throw BackupFormatException("Gagal membaca cadangan: ${e.message ?: "tidak diketahui"}.")
        }
    }

    /** Menandai hasil [prepareRestore] siap diterapkan pada peluncuran aplikasi berikutnya. */
    suspend fun confirmRestore() = withContext(Dispatchers.IO) { pendingRestore.markReady() }

    /** Membatalkan pemulihan yang belum disetujui dan membuang folder sementaranya. */
    suspend fun cancelRestore() = withContext(Dispatchers.IO) { pendingRestore.discardUnconfirmed() }

    private fun appVersionName(): String = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    } catch (e: Exception) {
        ""
    }

    private companion object {
        const val WORK_DIR = "backup"
    }
}
