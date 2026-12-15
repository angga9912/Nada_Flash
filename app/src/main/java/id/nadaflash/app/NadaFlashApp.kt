package id.nadaflash.app

import android.app.Application
import android.content.Context
import android.widget.Toast
import dagger.hilt.android.HiltAndroidApp
import id.nadaflash.app.data.backup.PendingRestore
import id.nadaflash.app.data.crash.CrashReporter
import id.nadaflash.app.data.local.NadaFlashDatabase

/** Titik masuk aplikasi; @HiltAndroidApp membuat container dependency Hilt. */
@HiltAndroidApp
class NadaFlashApp : Application() {

    private var restoreOutcome = PendingRestore.Outcome.NOTHING

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        // Dipasang paling awal supaya kerusakan apa pun sesudahnya, termasuk saat pemulihan, tercatat.
        CrashReporter.install(this)
        // Pemulihan dari cadangan diterapkan di sini, sebelum Hilt atau Room membuka database.
        restoreOutcome = PendingRestore(
            filesDir = filesDir,
            databaseFile = getDatabasePath(NadaFlashDatabase.DATABASE_NAME)
        ).applyIfReady()
    }

    override fun onCreate() {
        super.onCreate()
        val message = when (restoreOutcome) {
            PendingRestore.Outcome.APPLIED -> "Data berhasil dipulihkan dari cadangan."
            PendingRestore.Outcome.FAILED -> "Pemulihan gagal. Data lama tetap dipakai."
            PendingRestore.Outcome.NOTHING -> null
        }
        if (message != null) Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
