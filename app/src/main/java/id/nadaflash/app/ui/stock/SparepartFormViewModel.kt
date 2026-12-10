package id.nadaflash.app.ui.stock

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.nadaflash.app.data.repository.SparepartRepository
import id.nadaflash.app.data.repository.StockRepository
import id.nadaflash.app.domain.model.SparepartInput
import id.nadaflash.app.domain.util.SparepartRules
import id.nadaflash.app.ui.navigation.Routes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Isian form sparepart (angka disimpan sebagai teks seperti di form lain). */
data class SparepartFormState(
    val name: String = "",
    val category: String = "",
    val compatibility: String = "",
    val buyPrice: String = "",
    val sellPrice: String = "",
    /** Hanya dipakai saat sparepart baru. */
    val initialStock: String = "",
    val minStock: String = "2",
    val isEdit: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    /** Mode ubah, tetapi sparepart-nya tidak ada atau sudah diarsipkan. */
    val notFound: Boolean = false,
    val nameError: String? = null,
    /** Kesalahan dari penyimpanan (mis. nama dan kategori kembar). */
    val errorMessage: String? = null,
    /** Kategori yang pernah dipakai, untuk saran. */
    val categories: List<String> = emptyList(),
    /** Terisi setelah berhasil disimpan; layar menutup diri saat nilainya muncul. */
    val savedId: Long? = null
)

/** Form tambah / ubah sparepart. Mode ubah bila rute membawa argumen sparepartId. */
@HiltViewModel
class SparepartFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val sparepartRepository: SparepartRepository,
    private val stockRepository: StockRepository
) : ViewModel() {

    private val sparepartId: Long = savedStateHandle.get<Long>(Routes.ARG_SPAREPART_ID) ?: 0L

    private val _state = MutableStateFlow(
        SparepartFormState(isEdit = sparepartId > 0, isLoading = sparepartId > 0)
    )
    val state: StateFlow<SparepartFormState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            sparepartRepository.observeCategories().collect { categories ->
                _state.update { it.copy(categories = categories) }
            }
        }
        if (sparepartId > 0) {
            viewModelScope.launch {
                val part = sparepartRepository.getById(sparepartId)
                _state.update { current ->
                    if (part == null || !part.isActive) {
                        current.copy(isLoading = false, notFound = true)
                    } else {
                        current.copy(
                            name = part.name,
                            category = part.category,
                            compatibility = part.compatibility.orEmpty(),
                            buyPrice = part.buyPrice.takeIf { it > 0 }?.toString().orEmpty(),
                            sellPrice = part.sellPrice.takeIf { it > 0 }?.toString().orEmpty(),
                            minStock = part.minStock.toString(),
                            isLoading = false
                        )
                    }
                }
            }
        }
    }

    fun onNameChange(value: String) =
        _state.update { it.copy(name = value, nameError = null, errorMessage = null) }

    fun onCategoryChange(value: String) =
        _state.update { it.copy(category = value, errorMessage = null) }

    fun onCompatibilityChange(value: String) = _state.update { it.copy(compatibility = value) }

    fun onBuyPriceChange(value: String) = _state.update { it.copy(buyPrice = value.digitsOnly(12)) }

    fun onSellPriceChange(value: String) = _state.update { it.copy(sellPrice = value.digitsOnly(12)) }

    fun onInitialStockChange(value: String) = _state.update { it.copy(initialStock = value.digitsOnly(6)) }

    fun onMinStockChange(value: String) = _state.update { it.copy(minStock = value.digitsOnly(6)) }

    fun save() {
        val current = _state.value
        if (current.isSaving || current.isLoading || current.notFound) return
        SparepartRules.nameError(current.name)?.let { message ->
            _state.update { it.copy(nameError = message) }
            return
        }

        val input = SparepartInput(
            name = current.name,
            category = current.category,
            compatibility = current.compatibility,
            buyPrice = current.buyPrice.toRupiah(),
            sellPrice = current.sellPrice.toRupiah(),
            minStock = current.minStock.toCount()
        )

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                val id = if (sparepartId > 0) {
                    stockRepository.updateDetails(sparepartId, input)
                    sparepartId
                } else {
                    stockRepository.create(input, initialStock = current.initialStock.toCount())
                }
                _state.update { it.copy(isSaving = false, savedId = id) }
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
