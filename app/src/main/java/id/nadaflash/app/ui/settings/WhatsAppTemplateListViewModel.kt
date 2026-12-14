package id.nadaflash.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.nadaflash.app.data.repository.MessageTemplateRepository
import id.nadaflash.app.domain.message.WhatsAppTemplates
import id.nadaflash.app.domain.model.ServiceStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Satu baris di daftar template: pesan untuk satu status service. */
data class TemplateRow(
    val status: ServiceStatus,
    /** Isi template yang berlaku sekarang, buatan pemilik atau bawaan. */
    val body: String,
    val isCustom: Boolean
)

@HiltViewModel
class WhatsAppTemplateListViewModel @Inject constructor(
    repository: MessageTemplateRepository
) : ViewModel() {

    val rows: StateFlow<List<TemplateRow>> = repository.observeCustomBodies()
        .map { custom ->
            ServiceStatus.entries.map { status ->
                val own = custom[status.name]
                TemplateRow(
                    status = status,
                    body = own ?: WhatsAppTemplates.defaultFor(status),
                    isCustom = own != null
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
