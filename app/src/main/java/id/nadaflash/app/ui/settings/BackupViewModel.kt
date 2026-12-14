package id.nadaflash.app.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.nadaflash.app.data.backup.BackupManager
import id.nadaflash.app.data.backup.BackupPreferences
import id.nadaflash.app.data.backup.RestorePreview
import id.nadaflash.app.domain.backup.BackupFormatException
import id.nadaflash.app.domain.backup.BackupNames
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.ZoneId
import javax.inject.Inject

/** Pekerjaan yang sedang berjalan di layar Cadangkan & Pulihkan. */
enum class BackupWork { NONE, CREATING, READING }

data class BackupUiState(
    val lastBackupAt: Long? = null,
    val includePhotos: Boolean = true,
    val work: BackupWork = BackupWork.NONE,
    val progressDone: Int = 0,
    val progressTotal: Int = 0,
    /** Cadangan yang sudah diperiksa dan menunggu persetujuan pengguna. */
    val preview: RestorePreview? = null,
    /** True setelah pemulihan disetujui: aplikasi harus ditutup supaya data ditukar saat dibuka lagi. */
    val mustClose: Boolean = false
) {
    val isBusy: Boolean get() = work != BackupWork.NONE
}

sealed interface BackupEvent {
    data class Message(val text: String) : BackupEvent
}

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val manager: BackupManager,
    preferences: BackupPreferences
) : ViewModel() {

    private data class Local(
        val includePhotos: Boolean = true,
        val work: BackupWork = BackupWork.NONE,
        val done: Int = 0,
        val total: Int = 0,
        val preview: RestorePreview? = null,
        val mustClose: Boolean = false
    )

    private val local = MutableStateFlow(Local())

    val uiState: StateFlow<BackupUiState> = combine(preferences.lastBackupAt, local) { last, state ->
        BackupUiState(
            lastBackupAt = last,
            includePhotos = state.includePhotos,
            work = state.work,
            progressDone = state.done,
            progressTotal = state.total,
            preview = state.preview,
            mustClose = state.mustClose
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BackupUiState())

    private val eventChannel = Channel<BackupEvent>(Channel.BUFFERED)
    val events: Flow<BackupEvent> = eventChannel.receiveAsFlow()

    /** Nama berkas yang disarankan di pemilih berkas, mis. NadaFlash_Cadangan_20261214_0920.zip. */
    fun suggestedFileName(): String =
        BackupNames.fileName(System.currentTimeMillis(), ZoneId.systemDefault())

    fun setIncludePhotos(include: Boolean) = local.update { it.copy(includePhotos = include) }

    /** Dipanggil setelah pengguna memilih lokasi simpan; [destination] null bila pemilih dibatalkan. */
    fun createBackup(destination: Uri?) {
        if (destination == null || local.value.work != BackupWork.NONE) return
        viewModelScope.launch {
            local.update { it.copy(work = BackupWork.CREATING, done = 0, total = 0) }
            try {
                val result = manager.createBackup(destination, local.value.includePhotos) { done, total ->
                    local.update { it.copy(done = done, total = total) }
                }
                val photoText = if (result.includesPhotos) "${result.photoCount} foto, " else "tanpa foto, "
                send("Cadangan tersimpan ($photoText${BackupNames.formatSize(result.bytes)}).")
            } catch (e: CancellationException) {
                throw e
            } catch (e: BackupFormatException) {
                send(e.message ?: "Gagal membuat cadangan.")
            } catch (e: Exception) {
                send("Gagal membuat cadangan. Pastikan ruang penyimpanan cukup lalu coba lagi.")
            } finally {
                local.update { it.copy(work = BackupWork.NONE) }
            }
        }
    }

    /** Dipanggil setelah pengguna memilih berkas cadangan; [source] null bila pemilih dibatalkan. */
    fun prepareRestore(source: Uri?) {
        if (source == null || local.value.work != BackupWork.NONE) return
        viewModelScope.launch {
            local.update { it.copy(work = BackupWork.READING, preview = null) }
            try {
                val preview = manager.prepareRestore(source)
                local.update { it.copy(preview = preview) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: BackupFormatException) {
                send(e.message ?: "Berkas cadangan tidak bisa dipakai.")
            } catch (e: Exception) {
                send("Berkas cadangan tidak bisa dibaca. Pastikan ruang penyimpanan cukup lalu coba lagi.")
            } finally {
                local.update { it.copy(work = BackupWork.NONE) }
            }
        }
    }

    /** Pengguna menyetujui: tandai siap, lalu layar meminta aplikasi ditutup. */
    fun confirmRestore() {
        if (local.value.preview == null || local.value.work != BackupWork.NONE) return
        viewModelScope.launch {
            local.update { it.copy(work = BackupWork.READING) }
            try {
                manager.confirmRestore()
                local.update { it.copy(preview = null, mustClose = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                send("Gagal menyiapkan pemulihan. Coba lagi.")
            } finally {
                local.update { it.copy(work = BackupWork.NONE) }
            }
        }
    }

    /** Pengguna membatalkan: buang hasil ekstrak sementara, data tidak berubah. */
    fun cancelRestore() {
        if (local.value.preview == null) return
        local.update { it.copy(preview = null) }
        viewModelScope.launch {
            try {
                manager.cancelRestore()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Sisa folder sementara dibersihkan otomatis saat aplikasi dibuka lagi.
            }
        }
    }

    private suspend fun send(text: String) = eventChannel.send(BackupEvent.Message(text))
}
