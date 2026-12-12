package id.nadaflash.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.nadaflash.app.data.repository.DashboardRepository
import id.nadaflash.app.domain.dashboard.DashboardRanges
import id.nadaflash.app.domain.dashboard.DashboardSnapshot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Keadaan layar Beranda. [isLoading] true hanya sampai data pertama dari database tiba. */
data class DashboardUiState(
    val isLoading: Boolean = true,
    val data: DashboardSnapshot = DashboardSnapshot()
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    repository: DashboardRepository
) : ViewModel() {

    /**
     * Batas "hari ini" ikut bergeser saat lewat tengah malam: setiap jendela hari baru
     * membatalkan pengamatan lama dan memulai yang baru ([flatMapLatest]).
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<DashboardUiState> = DashboardRanges
        .windows(clock = System::currentTimeMillis)
        .flatMapLatest { window -> repository.observeDashboard(window) }
        .map { DashboardUiState(isLoading = false, data = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())
}
