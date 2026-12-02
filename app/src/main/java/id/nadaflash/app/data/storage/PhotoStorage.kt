package id.nadaflash.app.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

/**
 * Penyimpanan foto kondisi HP di memori internal aplikasi (filesDir/photos).
 *
 * Foto dari kamera/galeri diperkecil (sisi terpanjang [MAX_EDGE_PX]) dan diputar sesuai
 * EXIF sebelum disimpan sebagai JPEG, supaya 10.000 service tidak memenuhi penyimpanan HP.
 * Database hanya menyimpan path RELATIF (mis. "photos/SRV-20261201-001_1733....jpg").
 */
@Singleton
class PhotoStorage @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val counter = AtomicLong()

    /** Berkas absolut dari path relatif yang tersimpan di database. */
    fun resolve(relativePath: String): File = File(context.filesDir, relativePath)

    /** Menghapus file foto; true bila file ada dan berhasil dihapus. */
    fun delete(relativePath: String): Boolean = resolve(relativePath).delete()

    /**
     * Menyalin, memperkecil, dan menyimpan gambar dari [source] (galeri atau berkas kamera).
     * @return path relatif untuk disimpan di database
     * @throws IllegalStateException bila gambar tidak bisa dibaca
     */
    suspend fun saveFromUri(serviceNumber: String, source: Uri): String = withContext(Dispatchers.IO) {
        val decoded = decodeScaled(source) ?: error("Gambar tidak bisa dibaca.")
        val oriented = rotateByExif(decoded, readOrientation(source))

        val name = "${serviceNumber}_${System.currentTimeMillis()}_${counter.incrementAndGet()}.jpg"
        val dir = File(context.filesDir, DIR).apply { mkdirs() }
        File(dir, name).outputStream().use { out ->
            oriented.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        }
        oriented.recycle()
        "$DIR/$name"
    }

    /** Berkas kosong di cache untuk diisi aplikasi kamera. */
    fun newCameraFile(): File {
        val dir = File(context.cacheDir, CAMERA_DIR).apply { mkdirs() }
        return File(dir, "camera_${System.currentTimeMillis()}.jpg")
    }

    /** Alamat content:// untuk diberikan ke aplikasi kamera (lewat FileProvider). */
    fun cameraUri(file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    private fun decodeScaled(source: Uri): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        // Baca hemat memori: lewati piksel berlebih lebih dulu, lalu haluskan ke ukuran akhir.
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_EDGE_PX) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: return null

        val longest = max(bitmap.width, bitmap.height)
        if (longest <= MAX_EDGE_PX) return bitmap
        val ratio = MAX_EDGE_PX.toFloat() / longest
        val scaled = Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1),
            true
        )
        if (scaled !== bitmap) bitmap.recycle()
        return scaled
    }

    private fun readOrientation(source: Uri): Int =
        runCatching {
            context.contentResolver.openInputStream(source)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

    private fun rotateByExif(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }

    private companion object {
        const val DIR = "photos"
        const val CAMERA_DIR = "camera"
        const val MAX_EDGE_PX = 1600
        const val JPEG_QUALITY = 85
    }
}

/**
 * Membaca [file] sebagai bitmap yang tidak lebih besar dari kira-kira [maxEdgePx] piksel
 * (untuk gambar mini dan pratinjau). Null bila file hilang atau rusak.
 */
fun decodeSampledBitmap(file: File, maxEdgePx: Int): Bitmap? {
    if (!file.exists()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxEdgePx) sample *= 2
    return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
}
