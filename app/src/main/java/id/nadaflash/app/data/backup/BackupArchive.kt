package id.nadaflash.app.data.backup

import id.nadaflash.app.domain.backup.BackupCompatibility
import id.nadaflash.app.domain.backup.BackupFormatException
import id.nadaflash.app.domain.backup.BackupManifest
import id.nadaflash.app.domain.backup.BackupNames
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Membaca dan menulis berkas cadangan: zip berisi manifest.txt, database/nada_flash.db, dan
 * foto JPEG di folder photos. Format zip biasa dipilih supaya cadangan bisa dibuka di komputer untuk
 * mengambil foto bila perlu. Hanya memakai java.io dan java.util.zip, jadi bisa diuji di JVM.
 */
object BackupArchive {

    /** Batas jumlah entri; format zip klasik tidak menampung lebih dari 65.535 entri. */
    const val MAX_ENTRIES = 65_000

    private const val MAX_MANIFEST_BYTES = 64 * 1024

    data class Written(val photoCount: Int, val totalBytes: Long)

    data class Extracted(
        val manifest: BackupManifest,
        val database: File,
        /** Folder foto hasil ekstrak; null bila cadangan tidak memuat foto. */
        val photosDir: File?,
        val photoCount: Int
    )

    /**
     * Menulis cadangan ke [output] (tidak ditutup di sini). Foto yang hilang saat dibaca dilewati.
     * [onProgress] dipanggil setelah tiap entri selesai dengan (selesai, total).
     */
    fun write(
        output: OutputStream,
        manifest: BackupManifest,
        database: File,
        photos: List<File>,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
    ): Written {
        if (photos.size + 2 > MAX_ENTRIES) {
            throw BackupFormatException(
                "Foto terlalu banyak untuk satu berkas cadangan (${photos.size}). " +
                    "Matikan pilihan Sertakan foto untuk mencadangkan database saja."
            )
        }
        val counting = CountingOutputStream(output)
        val zip = ZipOutputStream(BufferedOutputStream(counting, BUFFER_SIZE))
        val total = 2 + photos.size
        var done = 0
        var photoCount = 0

        zip.setLevel(Deflater.DEFAULT_COMPRESSION)
        zip.putNextEntry(ZipEntry(BackupNames.MANIFEST_ENTRY))
        zip.write(manifest.serialize().toByteArray(Charsets.UTF_8))
        zip.closeEntry()
        onProgress(++done, total)

        zip.putNextEntry(ZipEntry(BackupNames.DATABASE_ENTRY))
        database.inputStream().use { it.copyTo(zip, BUFFER_SIZE) }
        zip.closeEntry()
        onProgress(++done, total)

        // Foto sudah berupa JPEG; dimampatkan lagi hanya membuang waktu.
        zip.setLevel(Deflater.NO_COMPRESSION)
        for (photo in photos) {
            if (photo.isFile) {
                zip.putNextEntry(ZipEntry(BackupNames.photoEntry(photo.name)))
                photo.inputStream().use { it.copyTo(zip, BUFFER_SIZE) }
                zip.closeEntry()
                photoCount++
            }
            onProgress(++done, total)
        }

        zip.finish()
        zip.flush()
        return Written(photoCount, counting.count)
    }

    /**
     * Mengekstrak cadangan dari [input] ke [targetDir]: database menjadi nada_flash.db dan foto
     * ke photos/. Entri dengan nama yang tidak dikenal atau berbahaya diabaikan, sehingga zip
     * yang dibuat dengan niat buruk tidak bisa menulis di luar [targetDir].
     */
    fun extract(input: InputStream, targetDir: File): Extracted {
        targetDir.mkdirs()
        val database = File(targetDir, BackupNames.STAGED_DATABASE)
        val photosDir = File(targetDir, BackupNames.PHOTOS_DIR)
        var manifest: BackupManifest? = null
        var hasDatabase = false
        var photoCount = 0

        val zip = ZipInputStream(BufferedInputStream(input, BUFFER_SIZE))
        while (true) {
            val entry = zip.nextEntry ?: break
            if (entry.isDirectory) continue
            val name = entry.name
            when {
                name == BackupNames.MANIFEST_ENTRY -> {
                    val text = readText(zip)
                    manifest = BackupManifest.parse(text)
                        ?: throw BackupFormatException(BackupCompatibility.MESSAGE_NOT_BACKUP)
                }

                name == BackupNames.DATABASE_ENTRY -> {
                    database.outputStream().buffered(BUFFER_SIZE).use { zip.copyTo(it, BUFFER_SIZE) }
                    hasDatabase = true
                }

                else -> {
                    val photoName = BackupNames.photoFileNameOrNull(name) ?: continue
                    photosDir.mkdirs()
                    File(photosDir, photoName).outputStream().buffered(BUFFER_SIZE)
                        .use { zip.copyTo(it, BUFFER_SIZE) }
                    photoCount++
                }
            }
        }

        val found = manifest
        if (found == null || !hasDatabase) {
            throw BackupFormatException("Berkas ini bukan cadangan Nada Flash.id yang utuh.")
        }
        if (!found.includesPhotos) {
            // Cadangan tanpa foto: buang entri foto yang mungkin terselip agar foto yang ada tidak diganti.
            photosDir.deleteRecursively()
            return Extracted(found, database, null, 0)
        }
        photosDir.mkdirs()
        return Extracted(found, database, photosDir, photoCount)
    }

    private fun readText(zip: ZipInputStream): String {
        val bytes = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        while (true) {
            val read = zip.read(buffer)
            if (read < 0) break
            bytes.write(buffer, 0, read)
            if (bytes.size() > MAX_MANIFEST_BYTES) {
                throw BackupFormatException(BackupCompatibility.MESSAGE_NOT_BACKUP)
            }
        }
        return bytes.toString(Charsets.UTF_8.name())
    }

    private const val BUFFER_SIZE = 64 * 1024

    /** Menghitung byte yang lewat, untuk melaporkan ukuran berkas cadangan. */
    private class CountingOutputStream(private val target: OutputStream) : OutputStream() {
        var count = 0L
            private set

        override fun write(b: Int) {
            target.write(b)
            count++
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            target.write(b, off, len)
            count += len
        }

        override fun flush() = target.flush()
    }
}
