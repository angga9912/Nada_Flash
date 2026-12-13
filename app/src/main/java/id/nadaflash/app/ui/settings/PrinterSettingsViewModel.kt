package id.nadaflash.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.nadaflash.app.data.print.BluetoothPrinter
import id.nadaflash.app.data.print.PrinterSettingsStore
import id.nadaflash.app.data.print.ThermalPrintService
import id.nadaflash.app.domain.print.PrintException
import id.nadaflash.app.domain.print.PrinterDevice
import id.nadaflash.app.domain.print.PrinterSettings
import id.nadaflash.app.domain.print.ThermalPaper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class PrinterSettingsUiState(
    val settings: PrinterSettings = PrinterSettings(),
    /** Perangkat Bluetooth yang sudah dipasangkan. */
    val devices: List<PrinterDevice> = emptyList(),
    /** False sampai pembacaan pertama selesai, supaya pesan "kosong" tidak berkedip. */
    val isLoaded: Boolean = false,
    val bluetoothAvailable: Boolean = true,
    val bluetoothEnabled: Boolean = true,
    val permissionGranted: Boolean = true,
    val isPrinting: Boolean = false
)

sealed interface PrinterSettingsEvent {
    data class Message(val text: String) : PrinterSettingsEvent
}

@HiltViewModel
class PrinterSettingsViewModel @Inject constructor(
    private val store: PrinterSettingsStore,
    private val printer: BluetoothPrinter,
    private val printService: ThermalPrintService
) : ViewModel() {

    private data class Local(
        val devices: List<PrinterDevice> = emptyList(),
        val isLoaded: Boolean = false,
        val available: Boolean = true,
        val enabled: Boolean = true,
        val permission: Boolean = true,
        val printing: Boolean = false
    )

    private val local = MutableStateFlow(Local())

    val uiState: StateFlow<PrinterSettingsUiState> = combine(store.settings, local) { settings, state ->
        PrinterSettingsUiState(
            settings = settings,
            devices = state.devices,
            isLoaded = state.isLoaded,
            bluetoothAvailable = state.available,
            bluetoothEnabled = state.enabled,
            permissionGranted = state.permission,
            isPrinting = state.printing
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PrinterSettingsUiState())

    private val eventChannel = Channel<PrinterSettingsEvent>(Channel.BUFFERED)
    val events: Flow<PrinterSettingsEvent> = eventChannel.receiveAsFlow()

    /** Membaca ulang daftar perangkat; dipanggil saat layar dibuka dan setiap kembali dari pengaturan Bluetooth. */
    fun refresh() {
        viewModelScope.launch {
            val devices = withContext(Dispatchers.IO) { printer.pairedDevices() }
            local.update {
                it.copy(
                    devices = devices,
                    isLoaded = true,
                    available = printer.isAvailable,
                    enabled = printer.isEnabled(),
                    permission = printer.hasPermission()
                )
            }
        }
    }

    fun onPermissionResult(granted: Boolean) {
        if (granted) {
            refresh()
        } else {
            viewModelScope.launch {
                eventChannel.send(
                    PrinterSettingsEvent.Message(
                        "Izin Bluetooth ditolak, jadi daftar printer tidak bisa ditampilkan."
                    )
                )
            }
        }
    }

    fun select(device: PrinterDevice) {
        store.selectPrinter(device)
        viewModelScope.launch {
            eventChannel.send(PrinterSettingsEvent.Message("Printer ${device.name} dipilih."))
        }
    }

    fun forget() = store.forgetPrinter()

    fun setPaper(paper: ThermalPaper) = store.setPaper(paper)

    fun printTest() {
        if (local.value.printing) return
        viewModelScope.launch {
            local.update { it.copy(printing = true) }
            try {
                val name = printService.printTestPage()
                eventChannel.send(PrinterSettingsEvent.Message("Halaman uji dikirim ke $name."))
            } catch (e: CancellationException) {
                throw e
            } catch (e: PrintException) {
                eventChannel.send(PrinterSettingsEvent.Message(e.message ?: "Gagal mencetak."))
            } catch (e: Exception) {
                eventChannel.send(
                    PrinterSettingsEvent.Message("Gagal mencetak. Periksa printer lalu coba lagi.")
                )
            } finally {
                local.update { it.copy(printing = false) }
            }
        }
    }
}
