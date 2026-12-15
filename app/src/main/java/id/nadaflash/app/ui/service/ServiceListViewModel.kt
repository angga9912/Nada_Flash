package id.nadaflash.app.ui.service

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import dagger.hilt.android.lifecycle.HiltViewModel
import id.nadaflash.app.data.local.relation.ServiceListItem
import id.nadaflash.app.data.repository.ServiceRepository
import id.nadaflash.app.domain.model.ServiceStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import javax.inject.Inject

/** Pilihan filter di atas daftar service. */
sealed class ServiceFilter(val label: String, val statuses: List<ServiceStatus>) {
    /** Semua status yang belum final (belum diambil / dibatalkan). */
    data object Active : ServiceFilter("Aktif", ServiceStatus.ACTIVE)

    data object All : ServiceFilter("Semua", ServiceStatus.entries.toList())

    data class Single(val status: ServiceStatus) : ServiceFilter(status.label, listOf(status))

    companion object {
        /**
         * Urutan chip: Aktif, Semua, lalu tiap status sesuai alur kerja.
         *
         * Sengaja by lazy. Bila daftar ini dibuat saat kelas ServiceFilter diinisialisasi, dan
         * Active atau All yang pertama kali dipakai, maka Active dan All masih kosong saat daftar
         * dibuat sehingga isinya null dan layar Service tertutup sendiri.
         */
        val options: List<ServiceFilter> by lazy {
            listOf(Active, All) + ServiceStatus.entries.map { Single(it) }
        }
    }
}

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class ServiceListViewModel @Inject constructor(
    repository: ServiceRepository
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _filter = MutableStateFlow<ServiceFilter>(ServiceFilter.Active)
    val filter: StateFlow<ServiceFilter> = _filter.asStateFlow()

    /**
     * Daftar service berhalaman. Ketikan ditunda 250 ms; mengganti filter atau menghapus
     * pencarian langsung dimuat. Satu pipeline memakai gabungan (filter, query) agar tidak
     * terjadi dua query berurutan saat keduanya berubah.
     */
    val services: Flow<PagingData<ServiceListItem>> = combine(
        _filter,
        _query.debounce { text -> if (text.isEmpty()) 0L else SEARCH_DEBOUNCE_MS }
    ) { filter, text -> filter to text }
        .distinctUntilChanged()
        .flatMapLatest { (filter, text) -> repository.pagingList(filter.statuses, text) }
        .cachedIn(viewModelScope)

    fun onQueryChange(value: String) {
        _query.value = value
    }

    fun onFilterChange(value: ServiceFilter) {
        _filter.value = value
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 250L
    }
}
