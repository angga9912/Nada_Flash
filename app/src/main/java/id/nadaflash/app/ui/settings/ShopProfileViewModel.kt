package id.nadaflash.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.nadaflash.app.data.repository.ShopProfileRepository
import id.nadaflash.app.domain.model.ShopProfileInput
import id.nadaflash.app.domain.util.ShopProfileRules
import id.nadaflash.app.ui.stock.digitsOnly
import id.nadaflash.app.ui.stock.toCount
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Isian form Profil Toko (garansi disimpan sebagai teks seperti form angka lain). */
data class ShopProfileFormState(
    val name: String = "",
    val address: String = "",
    val phone: String = "",
    val receiptFooter: String = "",
    val terms: String = "",
    val warrantyDays: String = "",
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val nameError: String? = null,
    val errorMessage: String? = null,
    /** Menjadi true setelah berhasil disimpan; layar menutup diri saat nilainya muncul. */
    val saved: Boolean = false
)

@HiltViewModel
class ShopProfileViewModel @Inject constructor(
    private val repository: ShopProfileRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ShopProfileFormState())
    val state: StateFlow<ShopProfileFormState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val profile = repository.get()
            _state.update {
                it.copy(
                    name = profile.name,
                    address = profile.address,
                    phone = profile.phone,
                    receiptFooter = profile.receiptFooter,
                    terms = profile.termsAndConditions,
                    warrantyDays = profile.defaultWarrantyDays.toString(),
                    isLoading = false
                )
            }
        }
    }

    fun onNameChange(value: String) =
        _state.update { it.copy(name = value.take(ShopProfileRules.MAX_NAME + 20), nameError = null, errorMessage = null) }

    fun onAddressChange(value: String) = _state.update { it.copy(address = value, errorMessage = null) }

    fun onPhoneChange(value: String) = _state.update { it.copy(phone = value, errorMessage = null) }

    fun onFooterChange(value: String) = _state.update { it.copy(receiptFooter = value, errorMessage = null) }

    fun onTermsChange(value: String) = _state.update { it.copy(terms = value, errorMessage = null) }

    fun onWarrantyChange(value: String) =
        _state.update { it.copy(warrantyDays = value.digitsOnly(3), errorMessage = null) }

    fun save() {
        val current = _state.value
        if (current.isSaving || current.isLoading) return
        ShopProfileRules.nameError(current.name)?.let { message ->
            _state.update { it.copy(nameError = message) }
            return
        }
        val input = ShopProfileInput(
            name = current.name,
            address = current.address,
            phone = current.phone,
            receiptFooter = current.receiptFooter,
            termsAndConditions = current.terms,
            defaultWarrantyDays = current.warrantyDays.toCount()
        )

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                repository.save(input)
                _state.update { it.copy(isSaving = false, saved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                _state.update { it.copy(isSaving = false, errorMessage = e.message ?: "Data tidak valid.") }
            } catch (e: Exception) {
                _state.update { it.copy(isSaving = false, errorMessage = "Gagal menyimpan. Silakan coba lagi.") }
            }
        }
    }
}
