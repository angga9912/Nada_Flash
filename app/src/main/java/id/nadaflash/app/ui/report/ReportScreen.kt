package id.nadaflash.app.ui.report

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.nadaflash.app.domain.report.ReportFormat
import id.nadaflash.app.domain.report.ReportPreset
import id.nadaflash.app.domain.report.ReportRange
import id.nadaflash.app.domain.report.ReportRanges
import id.nadaflash.app.ui.common.shareFile
import id.nadaflash.app.ui.common.viewFile

@Composable
fun ReportScreen(viewModel: ReportViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isExporting by viewModel.isExporting.collectAsStateWithLifecycle()
    var showPicker by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ReportEvent.Message -> snackbarHostState.showSnackbar(event.text)
                is ReportEvent.OpenFile -> {
                    val opened = if (event.share) {
                        context.shareFile(event.uri, event.mimeType, "Bagikan ${event.fileName}")
                    } else {
                        context.viewFile(event.uri, event.mimeType) ||
                            context.shareFile(event.uri, event.mimeType, "Bagikan ${event.fileName}")
                    }
                    if (!opened) {
                        snackbarHostState.showSnackbar("Tidak ada aplikasi yang bisa membuka atau membagikan berkas ini.")
                    }
                }
            }
        }
    }

    // Bila aplikasi dibiarkan terbuka lewat tengah malam, "Hari ini" ikut berganti saat kembali.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        ReportContent(
            state = state,
            isExporting = isExporting,
            onSelectPreset = { preset ->
                if (preset == ReportPreset.CUSTOM) showPicker = true else viewModel.selectPreset(preset)
            },
            onExport = viewModel::export,
            modifier = Modifier.padding(padding)
        )
    }

    if (showPicker) {
        RangePickerDialog(
            initial = state.range,
            onDismiss = { showPicker = false },
            onConfirm = { start, end ->
                viewModel.applyCustomRange(start, end)
                showPicker = false
            }
        )
    }
}

@Composable
private fun ReportContent(
    state: ReportUiState,
    isExporting: Boolean,
    onSelectPreset: (ReportPreset) -> Unit,
    onExport: (ReportFormat) -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = state.summary

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "title") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Laporan", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.weight(1f))
                ExportMenu(
                    enabled = summary != null && !summary.isEmpty && !isExporting,
                    isExporting = isExporting,
                    onExport = onExport
                )
            }
        }

        item(key = "periods") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = preset == state.preset,
                        onClick = { onSelectPreset(preset) },
                        label = { Text(preset.label) }
                    )
                }
            }
        }

        item(key = "range") {
            Text(
                text = formatRange(state.range),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (summary == null) {
            item(key = "loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            return@LazyColumn
        }

        if (summary.isEmpty) {
            item(key = "empty") { EmptyReportCard() }
            return@LazyColumn
        }

        item(key = "payments") { PaymentsCard(summary) }
        if (summary.income.buckets.size > 1) {
            item(key = "chart") { IncomeChartCard(summary) }
        }
        item(key = "profit") { ProfitCard(summary) }
        item(key = "activity") { ActivityCard(summary) }
        if (summary.topParts.isNotEmpty()) {
            item(key = "parts") { TopPartsCard(summary.topParts) }
        }
        if (summary.topBrands.isNotEmpty()) {
            item(key = "brands") { TopBrandsCard(summary.topBrands) }
        }
    }
}

@Composable
private fun ExportMenu(
    enabled: Boolean,
    isExporting: Boolean,
    onExport: (ReportFormat) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box {
        if (isExporting) {
            CircularProgressIndicator(modifier = Modifier.padding(12.dp).size(24.dp))
        } else {
            IconButton(onClick = { open = true }, enabled = enabled) {
                Icon(Icons.Filled.Share, contentDescription = "Ekspor laporan")
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text("Ekspor Excel (.xlsx)") },
                onClick = {
                    open = false
                    onExport(ReportFormat.XLSX)
                }
            )
            DropdownMenuItem(
                text = { Text("Ekspor PDF") },
                onClick = {
                    open = false
                    onExport(ReportFormat.PDF)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RangePickerDialog(
    initial: ReportRange,
    onDismiss: () -> Unit,
    onConfirm: (startPickerMillis: Long, endPickerMillis: Long?) -> Unit
) {
    val pickerState = rememberDateRangePickerState(
        initialSelectedStartDateMillis = ReportRanges.toPickerMillis(initial.startDate),
        initialSelectedEndDateMillis = ReportRanges.toPickerMillis(initial.endDate)
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = pickerState.selectedStartDateMillis != null,
                onClick = {
                    pickerState.selectedStartDateMillis?.let { start ->
                        onConfirm(start, pickerState.selectedEndDateMillis)
                    }
                }
            ) { Text("Terapkan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    ) {
        DateRangePicker(
            state = pickerState,
            modifier = Modifier.height(480.dp)
        )
    }
}
