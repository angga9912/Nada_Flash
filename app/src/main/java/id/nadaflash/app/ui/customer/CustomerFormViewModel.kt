package id.nadaflash.app.ui.customer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.nadaflash.app.data.local.entity.CustomerEntity
import id.nadaflash.app.data.repository.CustomerRepository
import id.nadaflash.app.data.repository.CustomerSaveResult
import id.nadaflash.app.ui.navigation.Routes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CustomerFormState(
    val name: String = "",
    val phone: String = "",
    val notes: String = "",
    val isEdit: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val nameError: String? = null,
    /** Pesan bila nomor + nama sudah terdaftar. */
    val duplicateMessage: String? = null,
    /** Terisi setelah berhasil disimpan; layar menutup diri saat nilainya muncul. */
    val savedCustomerId: Long? = null
)

/** Form tambah / ubah pelanggan. Mode ubah bila rute membawa argumen customerId. */
@HiltViewModel
class CustomerFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: CustomerRepository
) : ViewModel() {

    private val customerId: Long = savedStateHandle.get<Long>(Routes.ARG_CUSTOMER_ID) ?: 0L
    private var original: CustomerEntity? = null

    private val _state = MutableStateFlow(
        CustomerFormState(isEdit = customerId > 0, isLoading = customerId > 0)
    )
    val state: StateFlow<CustomerFormState> = _state.asStateFlow()

    init {
        if (customerId > 0) {
            viewModelScope.launch {
                val customer = repository.getById(customerId)
                original = customer
                _state.update { current ->
                    if (customer == null) {
                        current.copy(isLoading = false)
                    } else {
                        current.copy(
                            name = customer.name,
                            phone = customer.phone,
                            notes = customer.notes.orEmpty(),
                            isLoading = false
                        )
                    }
                }
            }
        }
    }

    fun onNameChange(value: String) =
        _state.update { it.copy(name = value, nameError = null, duplicateMessage = null) }

    fun onPhoneChange(value: String) =
        _state.update { it.copy(phone = value, duplicateMessage = null) }

    fun onNotesChange(value: String) = _state.update { it.copy(notes = value) }

    fun save() {
        val current = _state.value
        if (current.isSaving || current.isLoading) return
        if (current.name.isBlank()) {
            _state.update { it.copy(nameError = "Nama wajib diisi") }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true) }
            val base = original
            val result = if (customerId > 0 && base != null) {
                repository.update(
                    base.copy(name = current.name, phone = current.phone, notes = current.notes)
                )
            } else {
                repository.create(current.name, current.phone, current.notes)
            }
            _state.update { state ->
                when (result) {
                    is CustomerSaveResult.Saved ->
                        state.copy(isSaving = false, savedCustomerId = result.id)

                    is CustomerSaveResult.Duplicate -> state.copy(
                        isSaving = false,
                        duplicateMessage = "Pelanggan \"${result.existing.name}\" dengan nomor yang sama sudah terdaftar."
                    )
                }
            }
        }
    }
}
