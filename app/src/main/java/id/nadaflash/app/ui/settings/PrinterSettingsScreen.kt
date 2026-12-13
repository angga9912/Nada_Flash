package id.nadaflash.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.nadaflash.app.domain.print.PrinterDevice
import id.nadaflash.app.domain.print.PrinterSettings
import id.nadaflash.app.domain.print.ThermalPaper
import id.nadaflash.app.ui.print.openAppDetailsSettings
import id.nadaflash.app.ui.print.openBluetoothSettings
import id.nadaflash.app.ui.print.rememberBluetoothPermissionRequest

/**
 * Memilih printer thermal Bluetooth dan lebar kertasnya, lalu mencetak halaman uji. Printer
 * dipasangkan dulu di pengaturan Bluetooth HP; layar ini hanya memilih dari yang sudah terpasang.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrinterSettingsScreen(
    onBack: () -> Unit,
    viewModel: PrinterSettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val requestPermission = rememberBluetoothPermissionRequest(viewModel::onPermissionResult)

    // Daftar dibaca ulang setiap kembali dari pengaturan Bluetooth, jadi printer yang baru dipasangkan langsung muncul.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is PrinterSettingsEvent.Message -> snackbarHostState.showSnackbar(event.text)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Printer Thermal") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                // Inset status bar sudah ditangani Scaffold di NadaFlashRoot.
                windowInsets = WindowInsets(0, 0, 0, 0)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SelectedPrinterCard(
                    settings = state.settings,
                    isPrinting = state.isPrinting,
                    onPrintTest = viewModel::printTest,
                    onForget = viewModel::forget
                )
            }
            item {
                PaperCard(paper = state.settings.paper, onSelect = viewModel::setPaper)
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Printer yang sudah dipasangkan", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = viewModel::refresh) { Text("Muat ulang") }
                }
            }
            item {
                DevicesSection(
                    state = state,
                    onSelect = viewModel::select,
                    onRequestPermission = requestPermission,
                    onOpenBluetoothSettings = { context.openBluetoothSettings() },
                    onOpenAppSettings = { context.openAppDetailsSettings() }
                )
            }
        }
    }
}

@Composable
private fun SelectedPrinterCard(
    settings: PrinterSettings,
    isPrinting: Boolean,
    onPrintTest: () -> Unit,
    onForget: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Printer terpilih", style = MaterialTheme.typography.titleMedium)
            if (settings.isConfigured) {
                Text(settings.displayName, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = settings.address.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(onClick = onPrintTest, enabled = !isPrinting) {
                        if (isPrinting) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(if (isPrinting) "Mencetak..." else "Cetak Tes")
                    }
                    TextButton(onClick = onForget, enabled = !isPrinting) { Text("Lupakan") }
                }
            } else {
                Text(
                    text = "Belum ada printer dipilih. Pilih dari daftar di bawah.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PaperCard(paper: ThermalPaper, onSelect: (ThermalPaper) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Lebar kertas", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThermalPaper.entries.forEach { option ->
                    FilterChip(
                        selected = option == paper,
                        onClick = { onSelect(option) },
                        label = { Text(option.label) }
                    )
                }
            }
            Text(
                text = "Kertas 58 mm memuat ${ThermalPaper.MM_58.columns} karakter per baris, " +
                    "80 mm memuat ${ThermalPaper.MM_80.columns}. Lebarnya tertulis di gulungan kertas atau " +
                    "dus printer. Setelah memilih, tekan Cetak Tes untuk memastikan hasilnya pas.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DevicesSection(
    state: PrinterSettingsUiState,
    onSelect: (PrinterDevice) -> Unit,
    onRequestPermission: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenAppSettings: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            !state.isLoaded -> Unit

            !state.bluetoothAvailable ->
                InfoCard("HP ini tidak mendukung Bluetooth, jadi tidak bisa mencetak ke printer thermal.")

            !state.permissionGranted -> InfoCard(
                "Izin Bluetooth diperlukan untuk menampilkan dan memakai printer yang sudah dipasangkan."
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onRequestPermission) { Text("Izinkan Bluetooth") }
                    TextButton(onClick = onOpenAppSettings) { Text("Pengaturan Aplikasi") }
                }
            }

            !state.bluetoothEnabled -> InfoCard(
                "Bluetooth sedang mati. Nyalakan Bluetooth agar printer muncul di daftar."
            ) {
                Button(onClick = onOpenBluetoothSettings) { Text("Buka Pengaturan Bluetooth") }
            }

            state.devices.isEmpty() -> InfoCard(
                "Belum ada perangkat Bluetooth yang dipasangkan.\n\n" +
                    "1. Nyalakan printer dan dekatkan ke HP.\n" +
                    "2. Buka pengaturan Bluetooth HP, cari printer, lalu pasangkan. " +
                    "PIN biasanya 0000 atau 1234.\n" +
                    "3. Kembali ke layar ini, printer akan muncul di daftar."
            ) {
                Button(onClick = onOpenBluetoothSettings) { Text("Buka Pengaturan Bluetooth") }
            }

            else -> {
                state.devices.forEach { device ->
                    DeviceRow(
                        device = device,
                        selected = device.address == state.settings.address,
                        onClick = { onSelect(device) }
                    )
                }
                TextButton(onClick = onOpenBluetoothSettings) { Text("Pasangkan printer baru") }
            }
        }
    }
}

@Composable
private fun DeviceRow(device: PrinterDevice, selected: Boolean, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(device.name) },
        supportingContent = { Text(device.address) },
        leadingContent = {
            Icon(
                imageVector = if (device.looksLikePrinter) Icons.Filled.Print else Icons.Filled.Bluetooth,
                contentDescription = null
            )
        },
        trailingContent = { RadioButton(selected = selected, onClick = null) },
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@Composable
private fun InfoCard(text: String, actions: @Composable ColumnScope.() -> Unit = {}) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text, style = MaterialTheme.typography.bodyMedium)
            actions()
        }
    }
}
