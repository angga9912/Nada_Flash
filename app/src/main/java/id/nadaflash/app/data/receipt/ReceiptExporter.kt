package id.nadaflash.app.data.receipt

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import id.nadaflash.app.domain.receipt.Receipt
import id.nadaflash.app.domain.receipt.ReceiptFiles
import id.nadaflash.app.domain.receipt.ReceiptFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Hasil ekspor: alamat content:// siap dibagikan atau dibuka aplikasi lain. */
data class ExportedReceipt(val uri: Uri, val mimeType: String, val fileName: String)

/**
 * Menulis nota ke berkas sementara di cache (cache/receipts) dan memberi alamat FileProvider-nya.
 * Isi folder dikosongkan setiap kali ekspor baru supaya tidak menumpuk; Android juga boleh
 * menghapus cache kapan saja, dan nota selalu bisa dibuat ulang dari data service.
 */
@Singleton
class ReceiptExporter @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val renderer = ReceiptRenderer()

    suspend fun export(receipt: Receipt, format: ReceiptFormat, serviceNumber: String): ExportedReceipt =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, DIR).apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, ReceiptFiles.fileName(receipt.kind, serviceNumber, format))
            try {
                file.outputStream().buffered().use { out ->
                    when (format) {
                        ReceiptFormat.PDF -> renderer.writePdf(receipt, out)
                        ReceiptFormat.IMAGE -> renderer.writePng(receipt, out)
                    }
                }
            } catch (e: Exception) {
                file.delete()
                throw e
            }
            ExportedReceipt(
                uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file),
                mimeType = format.mimeType,
                fileName = file.name
            )
        }

    private companion object {
        const val DIR = "receipts"
    }
}
