package id.nadaflash.app.ui.stock

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.nadaflash.app.data.local.entity.SparepartEntity
import id.nadaflash.app.data.local.entity.StockMovementEntity
import id.nadaflash.app.data.repository.SparepartRepository
import id.nadaflash.app.data.repository.StockRepository
import id.nadaflash.app.ui.navigation.Routes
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
import javax.inject.Inject

data class SparepartDetailUiState(
    val isLoading: Boolean = true,
    /** Null setelah selesai memuat berarti sparepart tidak ditemukan. */
    val sparepart: SparepartEntity? = null,
    /** Riwayat mutasi, terbaru di atas. */
    val movements: List<StockMovementEntity> = emptyList(),
    val isBusy: Boolean = false
)

sealed interface SparepartDetailEvent {
    data class Message(val text: String) : SparepartDetailEvent

    /** Sparepart baru saja diarsipkan; layar kembali ke daftar. */
    data object Archived : SparepartDetailEvent
}

/** Detail satu sparepart: info, barang masuk, koreksi stok, arsip, dan riwayat mutasi. */
@HiltViewModel
class SparepartDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    sparepartRepository: SparepartRepository,
    private val stockRepository: StockRepository
) : ViewModel() {

    private val sparepartId: Long = checkNotNull(savedStateHandle.get<Long>(Routes.ARG_SPAREPART_ID))

    private val busy = MutableStateFlow(false)

    val uiState: StateFlow<SparepartDetailUiState> = combine(
        sparepartRepository.observe(sparepartId),
        sparepartRepository.observeMovements(sparepartId),
        busy
    ) { sparepart, movements, isBusy ->
        SparepartDetailUiState(
            isLoading = false,
            sparepart = sparepart,
            movements = movements,
            isBusy = isBusy
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SparepartDetailUiState())

    private val eventChannel = Channel<SparepartDetailEvent>(Channel.BUFFERED)
    val events: Flow<SparepartDetailEvent> = eventChannel.receiveAsFlow()

    fun restock(quantity: Int, unitCost: Long?, supplier: String, note: String) {
        runBusy {
            stockRepository.restock(sparepartId, quantity, unitCost, supplier, note)
            eventChannel.send(SparepartDetailEvent.Message("Stok bertambah $quantity."))
        }
    }

    fun correctStock(actualStock: Int, note: String) {
        runBusy {
            val delta = stockRepository.correctStock(sparepartId, actualStock, note)
            eventChannel.send(
                SparepartDetailEvent.Message("Stok dikoreksi menjadi $actualStock (${signedCount(delta)}).")
            )
        }
    }

    fun archive() {
        runBusy {
            stockRepository.archive(sparepartId)
            eventChannel.send(SparepartDetailEvent.Archived)
        }
    }

    /**
     * Menjalankan [block] sambil menandai layar sibuk. Kesalahan masukan ditampilkan
     * apa adanya (pesannya berbahasa Indonesia); kesalahan lain diganti pesan umum.
     */
    private fun runBusy(block: suspend () -> Unit) {
        viewModelScope.launch {
            busy.update { true }
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                eventChannel.send(SparepartDetailEvent.Message(e.message ?: "Data tidak valid."))
            } catch (e: Exception) {
                eventChannel.send(SparepartDetailEvent.Message("Gagal menyimpan. Silakan coba lagi."))
            } finally {
                busy.update { false }
            }
        }
    }
}
