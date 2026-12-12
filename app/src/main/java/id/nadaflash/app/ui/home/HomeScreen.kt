package id.nadaflash.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit,
    onOpenService: (Long) -> Unit,
    onOpenSparepart: (Long) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        onOpenSettings = onOpenSettings,
        onOpenService = onOpenService,
        onOpenSparepart = onOpenSparepart
    )
}

@Composable
private fun HomeContent(
    state: DashboardUiState,
    onOpenSettings: () -> Unit,
    onOpenService: (Long) -> Unit,
    onOpenSparepart: (Long) -> Unit
) {
    val data = state.data

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Beranda", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = "Pengaturan")
                }
            }
        }

        if (state.isLoading) {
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

        item(key = "income") { IncomeCard(data) }
        item(key = "status") { StatusSummaryCard(data.status) }

        if (!data.needsAttention) {
            item(key = "clear") {
                AllClearCard(noDataYet = data.status.active == 0 && data.incomeMonth == 0L)
            }
        }

        if (!data.readyForPickup.isEmpty) {
            item(key = "ready") {
                ServicePreviewCard(
                    title = "Siap diambil",
                    preview = data.readyForPickup,
                    onOpenService = onOpenService,
                    trailing = ::readyTrailing
                )
            }
        }

        if (!data.overdue.isEmpty) {
            item(key = "overdue") {
                ServicePreviewCard(
                    title = "Melewati estimasi",
                    preview = data.overdue,
                    onOpenService = onOpenService,
                    trailing = ::overdueTrailing,
                    showStatus = true
                )
            }
        }

        if (data.unpaid.serviceCount > 0) {
            item(key = "unpaid") { UnpaidCard(data) }
        }

        if (data.lowStockCount > 0) {
            item(key = "lowStock") { LowStockCard(data, onOpenSparepart) }
        }

        if (!data.warrantyEnding.isEmpty) {
            item(key = "warranty") {
                ServicePreviewCard(
                    title = "Garansi segera berakhir",
                    preview = data.warrantyEnding,
                    onOpenService = onOpenService,
                    trailing = ::warrantyTrailing
                )
            }
        }
    }
}
