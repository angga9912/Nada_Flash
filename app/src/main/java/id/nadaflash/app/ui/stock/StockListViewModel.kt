package id.nadaflash.app.ui.stock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import dagger.hilt.android.lifecycle.HiltViewModel
import id.nadaflash.app.data.local.entity.SparepartEntity
import id.nadaflash.app.data.repository.SparepartRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class StockListViewModel @Inject constructor(
    repository: SparepartRepository
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _lowOnly = MutableStateFlow(false)

    /** True = hanya sparepart yang menipis atau habis. */
    val lowOnly: StateFlow<Boolean> = _lowOnly.asStateFlow()

    /** Jumlah sparepart menipis atau habis, untuk label filter. */
    val lowCount: StateFlow<Int> = repository.observeLowStockCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /**
     * Daftar stok berhalaman. Pencarian ditunda 250 ms setelah ketikan terakhir; kolom
     * kosong dan pergantian filter langsung dimuat.
     */
    val items: Flow<PagingData<SparepartEntity>> = combine(
        _query
            .debounce { text -> if (text.isEmpty()) 0L else SEARCH_DEBOUNCE_MS }
            .distinctUntilChanged(),
        _lowOnly
    ) { text, low -> text to low }
        .distinctUntilChanged()
        .flatMapLatest { (text, low) -> repository.pagingList(text, low) }
        .cachedIn(viewModelScope)

    fun onQueryChange(value: String) {
        _query.value = value
    }

    fun onLowOnlyChange(value: Boolean) {
        _lowOnly.value = value
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 250L
    }
}
