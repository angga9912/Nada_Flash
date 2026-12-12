package id.nadaflash.app.ui.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.nadaflash.app.data.repository.ReportRepository
import id.nadaflash.app.domain.report.ReportPreset
import id.nadaflash.app.domain.report.ReportRange
import id.nadaflash.app.domain.report.ReportRanges
import id.nadaflash.app.domain.report.ReportSummary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.ZoneId
import javax.inject.Inject

/** Keadaan layar Laporan. [summary] null = angka periode ini sedang dimuat. */
data class ReportUiState(
    val preset: ReportPreset,
    val range: ReportRange,
    val summary: ReportSummary? = null
)

@HiltViewModel
class ReportViewModel @Inject constructor(
    private val repository: ReportRepository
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

    /** Dipanggil saat layar kembali tampil agar "hari ini" ikut berganti bila sudah lewat tengah malam. */
    fun refresh() {
        selection.update { it.copy(nowMillis = System.currentTimeMillis()) }
    }
}
