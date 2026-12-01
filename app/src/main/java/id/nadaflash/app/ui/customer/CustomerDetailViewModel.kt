package id.nadaflash.app.ui.customer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.nadaflash.app.data.local.entity.CustomerEntity
import id.nadaflash.app.data.local.relation.ServiceListItem
import id.nadaflash.app.data.repository.CustomerRepository
import id.nadaflash.app.data.repository.ServiceRepository
import id.nadaflash.app.ui.navigation.Routes
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CustomerDetailUiState(
    val isLoading: Boolean = true,
    /** Null setelah selesai memuat berarti pelanggan tidak ditemukan. */
    val customer: CustomerEntity? = null,
    val services: List<ServiceListItem> = emptyList()
)

sealed interface CustomerDetailEvent {
    data object Deleted : CustomerDetailEvent
    data object CannotDelete : CustomerDetailEvent
}

@HiltViewModel
class CustomerDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val customerRepository: CustomerRepository,
    serviceRepository: ServiceRepository
) : ViewModel() {

    private val customerId: Long = checkNotNull(savedStateHandle.get<Long>(Routes.ARG_CUSTOMER_ID))

    val uiState: StateFlow<CustomerDetailUiState> = combine(
        customerRepository.observe(customerId),
        serviceRepository.observeListByCustomer(customerId)
    ) { customer, services ->
        CustomerDetailUiState(isLoading = false, customer = customer, services = services)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CustomerDetailUiState())

    private val eventChannel = Channel<CustomerDetailEvent>(Channel.BUFFERED)
    val events: Flow<CustomerDetailEvent> = eventChannel.receiveAsFlow()

    fun delete() {
        val customer = uiState.value.customer ?: return
        viewModelScope.launch {
            val deleted = customerRepository.delete(customer)
            eventChannel.send(
                if (deleted) CustomerDetailEvent.Deleted else CustomerDetailEvent.CannotDelete
            )
        }
    }
}
