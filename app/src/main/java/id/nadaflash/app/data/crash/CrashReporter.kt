package id.nadaflash.app.data.crash

import android.content.Context
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import id.nadaflash.app.domain.crash.CrashReport
import java.io.File

/**
 * Menyimpan laporan kerusakan terakhir ke satu berkas di memori internal aplikasi dan
 * membacanya lagi saat aplikasi dibuka berikutnya. Tidak ada yang dikirim otomatis; pengguna
 * sendiri yang memilih membagikannya.
 */
class CrashReporter(private val file: File) {

    fun write(report: String) {
        file.parentFile?.mkdirs()
        file.writeText(report)
    }

    /** Laporan yang belum dilihat, atau null bila tidak ada. */
    fun read(): String? = if (file.isFile) file.readText().takeIf { it.isNotBlank() } else null

    fun clear() {
        file.delete()
    }

    companion object {
        private const val PATH = "crash/last_crash.txt"

        fun forContext(context: Context): CrashReporter = CrashReporter(File(context.filesDir, PATH))

        /**
         * Memasang pencatat untuk kerusakan yang tidak tertangani. Pencatat lama (yang menutup
         * aplikasi) tetap dijalankan sesudahnya, jadi perilaku aplikasi tidak berubah.
         */
        fun install(context: Context) {
            val reporter = forContext(context)
            val environment = environmentOf(context)
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, error ->
                try {
                    reporter.write(
                        CrashReport.format(error, thread.name, System.currentTimeMillis(), environment)
                    )
                } catch (writeError: Throwable) {
                    // Gagal mencatat tidak boleh menimpa kerusakan aslinya.
                }
                previous?.uncaughtException(thread, error)
            }
        }

        private fun environmentOf(context: Context): CrashReport.Environment {
            val info = try {
                context.packageManager.getPackageInfo(context.packageName, 0)
            } catch (e: Exception) {
                null
            }
            return CrashReport.Environment(
                appVersionName = info?.versionName.orEmpty(),
                appVersionCode = info?.let { PackageInfoCompat.getLongVersionCode(it) } ?: 0L,
                sdkInt = Build.VERSION.SDK_INT,
                device = "${Build.MANUFACTURER} ${Build.MODEL}"
            )
        }
    }
}
