package id.nadaflash.app.data.report

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import id.nadaflash.app.data.repository.ReportRepository
import id.nadaflash.app.data.repository.ShopProfileRepository
import id.nadaflash.app.domain.report.ReportDocumentBuilder
import id.nadaflash.app.domain.report.ReportFiles
import id.nadaflash.app.domain.report.ReportFormat
import id.nadaflash.app.domain.report.ReportSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Hasil ekspor: alamat content:// siap dibagikan atau dibuka aplikasi lain. */
data class ExportedReport(val uri: Uri, val mimeType: String, val fileName: String)

/**
 * Menulis laporan ke berkas sementara di cache (cache/reports) dan memberi alamat FileProvider-nya.
 * Isi folder dikosongkan setiap ekspor baru; laporan selalu bisa dibuat ulang dari data.
 */
@Singleton
class ReportExporter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val reportRepository: ReportRepository,
    private val shopProfileRepository: ShopProfileRepository
) {
    suspend fun export(summary: ReportSummary, format: ReportFormat): ExportedReport =
        withContext(Dispatchers.IO) {
            val range = summary.range
            val payments = reportRepository.getPaymentRows(range)
            val services = reportRepository.getServiceRows(range)
            val shop = shopProfileRepository.get()
            val document = ReportDocumentBuilder.build(
                shopName = shop.name,
                summary = summary,
                payments = payments,
                services = services,
                generatedAt = System.currentTimeMillis()
            )

            val dir = File(context.cacheDir, DIR).apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, ReportFiles.fileName(range, format))
            try {
                file.outputStream().buffered().use { out ->
                    when (format) {
                        ReportFormat.XLSX -> XlsxWriter.write(ReportXlsx.toSheets(document, range.zone), out)
                        ReportFormat.PDF -> ReportPdfRenderer(range.zone).write(document, out)
                    }
                }
            } catch (e: Exception) {
                file.delete()
                throw e
            }
            ExportedReport(
                uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file),
                mimeType = format.mimeType,
                fileName = file.name
            )
        }

    private companion object {
        const val DIR = "reports"
    }
}
