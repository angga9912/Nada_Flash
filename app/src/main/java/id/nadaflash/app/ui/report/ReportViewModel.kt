package id.nadaflash.app.ui.report

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.nadaflash.app.data.report.ReportExporter
import id.nadaflash.app.data.repository.ReportRepository
import id.nadaflash.app.domain.report.ReportFormat
import id.nadaflash.app.domain.report.ReportPreset
import id.nadaflash.app.domain.report.ReportRange
import id.nadaflash.app.domain.report.ReportRanges
import id.nadaflash.app.domain.report.ReportSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.ZoneId
import javax.inject.Inject

/** Keadaan layar Laporan. [summary] null = angka periode ini sedang dimuat. */
data class ReportUiState(
    val preset: ReportPreset,
    val range: ReportRange,
    val summary: ReportSummary? = null
)

/** Kejadian sekali jalan untuk layar Laporan. */
sealed interface ReportEvent {
    data class Message(val text: String) : ReportEvent

    /** Berkas sudah jadi: [share] true = buka pilihan Bagikan, false = buka di aplikasi pembaca. */
    data class OpenFile(
        val uri: Uri,
        val mimeType: String,
        val fileName: String,
        val share: Boolean
    ) : ReportEvent
}

@HiltViewModel
class ReportViewModel @Inject constructor(
    private val repository: ReportRepository,
    private val exporter: ReportExporter
) : ViewModel() {

    private data class Selection(
        val preset: ReportPreset,
        val custom: ReportRange?,
        /** Waktu saat pilihan dibuat; dipakai menentukan "hari ini". */
        val nowMillis: Long
    )

    private val zone: ZoneId = ZoneId.systemDefault()
    private val selection = MutableStateFlow(Selection(ReportPreset.THIS_MONTH, null, System.currentTimeMillis()))

    private fun rangeOf(selection: Selection): ReportRange = ReportRanges.forPreset(
        preset = selection.preset,
        today = ReportRanges.todayAt(selection.nowMillis, zone),
        zone = zone,
        custom = selection.custom
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<ReportUiState> = selection
        .map { it.preset to rangeOf(it) }
        .distinctUntilChanged()
        .flatMapLatest { (preset, range) ->
            repository.observeReport(range)
                .map { ReportUiState(preset, range, it) }
                .onStart { emit(ReportUiState(preset, range)) }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            selection.value.let { ReportUiState(it.preset, rangeOf(it)) }
        )

    /** Pilihan cepat selain "Pilih tanggal" (yang membuka dialog di layar). */
    fun selectPreset(preset: ReportPreset) {
        if (preset == ReportPreset.CUSTOM) return
        selection.update { it.copy(preset = preset, nowMillis = System.currentTimeMillis()) }
    }

    /** Rentang bebas dari date picker; [endPickerMillis] null berarti satu hari saja. */
    fun applyCustomRange(startPickerMillis: Long, endPickerMillis: Long?) {
        val start = ReportRanges.dateFromPickerMillis(startPickerMillis)
        val end = endPickerMillis?.let { ReportRanges.dateFromPickerMillis(it) } ?: start
        val range = ReportRanges.between(start, end, zone)
        selection.update { Selection(ReportPreset.CUSTOM, range, System.currentTimeMillis()) }
    }

    private val eventChannel = Channel<ReportEvent>(Channel.BUFFERED)
    val events: Flow<ReportEvent> = eventChannel.receiveAsFlow()

    private val exporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = exporting.asStateFlow()

    /**
     * Membuat berkas laporan untuk periode yang sedang tampil. Excel dibagikan (bisa disimpan ke
     * Drive/WhatsApp/aplikasi spreadsheet); PDF langsung dibuka di aplikasi pembaca.
     */
    fun export(format: ReportFormat) {
        val summary = state.value.summary ?: return
        if (!exporting.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                val exported = exporter.export(summary, format)
                eventChannel.send(
                    ReportEvent.OpenFile(
                        uri = exported.uri,
                        mimeType = exported.mimeType,
                        fileName = exported.fileName,
                        share = format == ReportFormat.XLSX
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                eventChannel.send(ReportEvent.Message("Gagal membuat laporan. Silakan coba lagi."))
            } finally {
                exporting.value = false
            }
        }
    }

    /** Dipanggil saat layar kembali tampil agar "hari ini" ikut berganti bila sudah lewat tengah malam. */
    fun refresh() {
        selection.update { it.copy(nowMillis = System.currentTimeMillis()) }
    }
}
