package id.nadaflash.app.ui.service

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.nadaflash.app.data.local.entity.CustomerEntity
import id.nadaflash.app.data.repository.CustomerRepository
import id.nadaflash.app.data.repository.NewServiceInput
import id.nadaflash.app.data.repository.PhoneModelRepository
import id.nadaflash.app.data.repository.ServiceIntakeRepository
import id.nadaflash.app.domain.util.DateInput
import id.nadaflash.app.ui.navigation.Routes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ServiceFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val customerRepository: CustomerRepository,
    private val phoneModelRepository: PhoneModelRepository,
    private val intakeRepository: ServiceIntakeRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ServiceFormState())
    val state: StateFlow<ServiceFormState> = _state.asStateFlow()

    private var customerSearchJob: Job? = null
    private var brandJob: Job? = null
    private var modelJob: Job? = null

    /** Kamus bawaan HP diisi sekali; pencarian saran menunggu sampai selesai. */
    private val seedJob: Job = viewModelScope.launch {
        try {
            phoneModelRepository.ensureSeeded()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Tanpa kamus bawaan, form tetap bisa dipakai (ketik manual).
        }
    }

    init {
        loadBrandSuggestions("")

        // Dibuka dari detail pelanggan: pelanggan langsung terpilih.
        val preselectedId = savedStateHandle.get<Long>(Routes.ARG_CUSTOMER_ID) ?: 0L
        if (preselectedId > 0) {
            viewModelScope.launch {
                customerRepository.getById(preselectedId)?.let { customer ->
                    _state.update { it.copy(selectedCustomer = customer) }
                }
            }
        }
    }

    /** Ubah isian sederhana; kesalahan lama dihapus agar tidak membingungkan saat mengetik. */
    fun update(transform: ServiceFormState.() -> ServiceFormState) {
        _state.update { it.transform().copy(errors = ServiceFormErrors(), saveError = null) }
    }

    // ---------- Pelanggan ----------

    fun onCustomerQueryChange(query: String) {
        update { copy(customerQuery = query) }
        customerSearchJob?.cancel()
        if (query.isBlank()) {
            _state.update { it.copy(customerSuggestions = emptyList()) }
            return
        }
        customerSearchJob = viewModelScope.launch {
            val results = customerRepository.search(query, limit = CUSTOMER_SUGGESTION_LIMIT)
            _state.update { it.copy(customerSuggestions = results) }
        }
    }

    fun onSelectCustomer(customer: CustomerEntity) = update {
        copy(
            selectedCustomer = customer,
            customerQuery = "",
            customerSuggestions = emptyList(),
            newCustomerMode = false
        )
    }

    fun onClearCustomer() = update { copy(selectedCustomer = null) }

    fun onNewCustomerMode(enabled: Boolean) = update {
        copy(newCustomerMode = enabled, customerQuery = "", customerSuggestions = emptyList())
    }

    // ---------- Merek & tipe ----------

    fun onBrandChange(brand: String) {
        update { copy(brand = brand) }
        loadBrandSuggestions(brand)
        loadModelSuggestions(brand, _state.value.model)
    }

    fun onPickBrand(brand: String) {
        update { copy(brand = brand) }
        loadBrandSuggestions(brand)
        loadModelSuggestions(brand, "")
    }

    fun onModelChange(model: String) {
        update { copy(model = model) }
        loadModelSuggestions(_state.value.brand, model)
    }

    fun onPickModel(model: String) {
        update { copy(model = model) }
        loadModelSuggestions(_state.value.brand, model)
    }

    private fun loadBrandSuggestions(query: String) {
        brandJob?.cancel()
        brandJob = viewModelScope.launch {
            seedJob.join()
            val suggestions = phoneModelRepository.suggestBrands(query, limit = BRAND_SUGGESTION_LIMIT)
            _state.update { it.copy(brandSuggestions = suggestions) }
        }
    }

    private fun loadModelSuggestions(brand: String, query: String) {
        modelJob?.cancel()
        modelJob = viewModelScope.launch {
            seedJob.join()
            val suggestions = phoneModelRepository.suggestModels(brand, query, limit = MODEL_SUGGESTION_LIMIT)
            _state.update { it.copy(modelSuggestions = suggestions) }
        }
    }

    // ---------- Isian khusus ----------

    fun onImeiChange(value: String) = update { copy(imei = value.filter(Char::isDigit).take(MAX_IMEI_DIGITS)) }

    fun onEstimatedCostChange(value: String) =
        update { copy(estimatedCost = value.filter(Char::isDigit).take(MAX_MONEY_DIGITS)) }

    fun onDownPaymentChange(value: String) =
        update { copy(downPayment = value.filter(Char::isDigit).take(MAX_MONEY_DIGITS)) }

    /** [pickerMillis] dari DatePicker (tengah malam UTC); null = hapus tanggal. */
    fun onEstimatedDoneDatePicked(pickerMillis: Long?) =
        update { copy(estimatedDoneAt = pickerMillis?.let { DateInput.endOfDayMillis(it) }) }

    // ---------- Simpan ----------

    fun save() {
        val current = _state.value
        if (current.isSaving) return

        val errors = ServiceFormValidator.validate(current)
        if (errors.hasError) {
            _state.update { it.copy(errors = errors) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, saveError = null) }
            try {
                val customerId = current.selectedCustomer?.id
                    ?: customerRepository.createOrGet(
                        name = current.newCustomerName,
                        phone = current.newCustomerPhone,
                        notes = null
                    )
                val received = intakeRepository.receive(
                    NewServiceInput(
                        customerId = customerId,
                        brand = current.brand,
                        model = current.model,
                        imei = current.imei,
                        withCharger = current.withCharger,
                        withSimCard = current.withSimCard,
                        withMemoryCard = current.withMemoryCard,
                        withCase = current.withCase,
                        accessoriesNote = current.accessoriesNote,
                        physicalCondition = current.physicalCondition,
                        complaint = current.complaint,
                        screenLockType = current.screenLockType,
                        screenLockSecret = current.screenLockSecret,
                        estimatedCost = current.estimatedCost.toMoney(),
                        estimatedDoneAt = current.estimatedDoneAt,
                        downPayment = current.downPayment.toMoney(),
                        downPaymentMethod = current.downPaymentMethod
                    )
                )
                _state.update { it.copy(isSaving = false, received = received) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(isSaving = false, saveError = "Gagal menyimpan: ${e.message ?: "kesalahan tidak dikenal"}")
                }
            }
        }
    }

    private companion object {
        const val CUSTOMER_SUGGESTION_LIMIT = 5
        const val BRAND_SUGGESTION_LIMIT = 10
        const val MODEL_SUGGESTION_LIMIT = 8
        const val MAX_IMEI_DIGITS = 17
        const val MAX_MONEY_DIGITS = 12
    }
}
