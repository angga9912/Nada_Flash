package id.nadaflash.app.ui.report

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.nadaflash.app.domain.report.ReportPreset
import id.nadaflash.app.domain.report.ReportRange
import id.nadaflash.app.domain.report.ReportRanges

@Composable
fun ReportScreen(viewModel: ReportViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showPicker by remember { mutableStateOf(false) }

    // Bila aplikasi dibiarkan terbuka lewat tengah malam, "Hari ini" ikut berganti saat kembali.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    ReportContent(
        state = state,
        onSelectPreset = { preset ->
            if (preset == ReportPreset.CUSTOM) showPicker = true else viewModel.selectPreset(preset)
        }
    )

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
    onSelectPreset: (ReportPreset) -> Unit
) {
    val summary = state.summary

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "title") {
            Text("Laporan", style = MaterialTheme.typography.headlineMedium)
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
