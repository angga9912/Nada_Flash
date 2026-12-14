package id.nadaflash.app.ui.settings

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.nadaflash.app.data.repository.MessageTemplateRepository
import id.nadaflash.app.data.repository.ShopProfileRepository
import id.nadaflash.app.domain.message.TemplatePlaceholders
import id.nadaflash.app.domain.message.WhatsAppTemplates
import id.nadaflash.app.domain.model.ServiceStatus
import id.nadaflash.app.ui.navigation.Routes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TemplateEditUiState(
    /** Status yang templatenya diedit; null bila alamat layar tidak valid. */
    val status: ServiceStatus? = null,
    val isLoaded: Boolean = false,
    val field: TextFieldValue = TextFieldValue(""),
    /** True bila isi sekarang berbeda dari yang tersimpan. */
    val isDirty: Boolean = false,
    val isDefault: Boolean = true,
    val preview: String = "",
    val unknownPlaceholders: List<String> = emptyList(),
    val isSaving: Boolean = false
) {
    val length: Int get() = field.text.length
}

sealed interface TemplateEditEvent {
    data class Message(val text: String) : TemplateEditEvent

    /** Tersimpan, layar boleh ditutup. */
    data object Saved : TemplateEditEvent
}

@HiltViewModel
class WhatsAppTemplateEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: MessageTemplateRepository,
    private val shopProfile: ShopProfileRepository
) : ViewModel() {

    private val status: ServiceStatus? = savedStateHandle.get<String>(Routes.ARG_TEMPLATE_STATUS)
        ?.let { name -> ServiceStatus.entries.firstOrNull { it.name == name } }

    private var savedBody: String = ""
    private var shopName: String = ""

    private val _uiState = MutableStateFlow(TemplateEditUiState(status = status))
    val uiState: StateFlow<TemplateEditUiState> = _uiState.asStateFlow()

    private val eventChannel = Channel<TemplateEditEvent>(Channel.BUFFERED)
    val events: Flow<TemplateEditEvent> = eventChannel.receiveAsFlow()

    init {
        if (status != null) {
            viewModelScope.launch {
                savedBody = repository.bodyFor(status)
                shopName = runCatching { shopProfile.get().name }.getOrDefault("")
                setText(TextFieldValue(savedBody, TextRange(savedBody.length)))
                _uiState.update { it.copy(isLoaded = true) }
            }
        }
    }

    fun onFieldChange(value: TextFieldValue) {
        if (!_uiState.value.isLoaded) return
        // Teks terlalu panjang diabaikan; kursor dan pilihan tetap boleh bergerak.
        if (value.text.length > TemplatePlaceholders.MAX_LENGTH) return
        setText(value)
    }

    /** Menyisipkan placeholder di kursor, atau menggantikan teks yang sedang dipilih. */
    fun insertPlaceholder(key: String) {
        val current = _uiState.value.field
        val edit = TemplatePlaceholders.insertAt(
            text = current.text,
            selectionStart = current.selection.start,
            selectionEnd = current.selection.end,
            key = key
        )
        if (edit.text.length > TemplatePlaceholders.MAX_LENGTH) return
        setText(TextFieldValue(edit.text, TextRange(edit.cursor)))
    }

    /** Mengisi kolom dengan template bawaan. Baru tersimpan setelah Simpan ditekan. */
    fun useDefault() {
        val target = status ?: return
        val body = WhatsAppTemplates.defaultFor(target)
        setText(TextFieldValue(body, TextRange(body.length)))
    }

    fun save() {
        val target = status ?: return
        val state = _uiState.value
        if (!state.isLoaded || state.isSaving) return
        if (state.field.text.isBlank()) {
            viewModelScope.launch {
                eventChannel.send(TemplateEditEvent.Message("Isi template tidak boleh kosong."))
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                repository.save(target.name, state.field.text)
                eventChannel.send(TemplateEditEvent.Saved)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                eventChannel.send(TemplateEditEvent.Message("Gagal menyimpan template. Coba lagi."))
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    private fun setText(value: TextFieldValue) {
        val target = status
        val text = value.text
        _uiState.update {
            it.copy(
                field = value,
                isDirty = text != savedBody,
                isDefault = target != null && text.trim() == WhatsAppTemplates.defaultFor(target),
                preview = WhatsAppTemplates.render(text, TemplatePlaceholders.sampleValues(shopName)),
                unknownPlaceholders = TemplatePlaceholders.unknownIn(text)
            )
        }
    }
}
