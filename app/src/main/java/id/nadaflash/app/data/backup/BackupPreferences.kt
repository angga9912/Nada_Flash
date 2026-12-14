package id.nadaflash.app.data.backup

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Mencatat kapan cadangan terakhir berhasil dibuat, untuk ditampilkan di layar Cadangkan & Pulihkan. */
@Singleton
class BackupPreferences @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private val _lastBackupAt = MutableStateFlow(read())

    /** Waktu cadangan terakhir (epoch ms), atau null bila belum pernah. */
    val lastBackupAt: StateFlow<Long?> = _lastBackupAt.asStateFlow()

    fun markBackupDone(at: Long) {
        prefs.edit().putLong(KEY_LAST_BACKUP, at).apply()
        _lastBackupAt.value = at
    }

    private fun read(): Long? = prefs.getLong(KEY_LAST_BACKUP, 0L).takeIf { it > 0L }

    private companion object {
        const val FILE = "backup_prefs"
        const val KEY_LAST_BACKUP = "last_backup_at"
    }
}
