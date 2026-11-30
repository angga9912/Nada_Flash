package id.nadaflash.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.nadaflash.app.data.local.dao.ServiceOrderDao
import id.nadaflash.app.domain.model.ServiceStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * ViewModel sementara Beranda. Tujuannya membuktikan rantai Hilt -> Room -> Flow -> UI
 * sudah tersambung dengan benar; dashboard lengkap dibuat di Tahap 5.
 * (Nanti ViewModel meminta Repository, bukan DAO langsung.)
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    serviceOrderDao: ServiceOrderDao
) : ViewModel() {

    /** Jumlah service berstatus "Diterima" (belum dikerjakan). */
    val receivedCount: StateFlow<Int> = serviceOrderDao
        .observeCount(ServiceStatus.RECEIVED)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
}
