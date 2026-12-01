package id.nadaflash.app.ui.service

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import id.nadaflash.app.data.local.relation.ServiceListItem
import id.nadaflash.app.ui.common.StatusBadge
import id.nadaflash.app.ui.common.formatDate
import id.nadaflash.app.ui.common.formatRupiah

/**
 * Tab "Service": daftar berhalaman dengan filter status dan pencarian cepat
 * (nomor service, IMEI, nama, nomor HP, merek/tipe).
 * Layar detail dibuat di Tahap 3C; sampai saat itu baris belum bisa dibuka.
 */
@Composable
fun ServiceListScreen(
    modifier: Modifier = Modifier,
    onOpenService: ((Long) -> Unit)? = null,
    viewModel: ServiceListViewModel = hiltViewModel()
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val services = viewModel.services.collectAsLazyPagingItems()

    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = "Service",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
        )

        OutlinedTextField(
            value = query,
            onValueChange = viewModel::onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            singleLine = true,
            placeholder = { Text("Cari nomor, IMEI, nama, HP, atau tipe") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { viewModel.onQueryChange("") }) {
                        Icon(Icons.Filled.Close, contentDescription = "Hapus pencarian")
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(items = ServiceFilter.options, key = { it.label }) { option ->
                FilterChip(
                    selected = option == filter,
                    onClick = { viewModel.onFilterChange(option) },
                    label = { Text(option.label) }
                )
            }
        }

        val refreshState = services.loadState.refresh
        when {
            refreshState is LoadState.Error -> {
                CenteredMessage(
                    message = "Gagal memuat daftar service.",
                    actionLabel = "Coba lagi",
                    onAction = { services.retry() }
                )
            }

            refreshState is LoadState.Loading && services.itemCount == 0 -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            services.itemCount == 0 -> {
                CenteredMessage(message = emptyMessage(query, filter))
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    // Ruang di bawah agar baris terakhir tidak tertutup tombol "Service Baru".
                    contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp)
                ) {
                    items(
                        count = services.itemCount,
                        key = services.itemKey { it.id }
                    ) { index ->
                        val item = services[index]
                        if (item != null) {
                            ServiceRow(
                                item = item,
                                onClick = onOpenService?.let { open -> { open(item.id) } }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun emptyMessage(query: String, filter: ServiceFilter): String = when {
    query.isNotBlank() -> "Tidak ada service yang cocok dengan \"$query\"."
    filter == ServiceFilter.Active ->
        "Belum ada service yang sedang berjalan.\nTekan \"Service Baru\" untuk menerima service."
    filter == ServiceFilter.All ->
        "Belum ada service.\nTekan \"Service Baru\" untuk menerima service pertama."
    else -> "Tidak ada service berstatus ${filter.label}."
}

@Composable
private fun ServiceRow(item: ServiceListItem, onClick: (() -> Unit)?) {
    val rowModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Column(modifier = rowModifier) {
        ListItem(
            overlineContent = { Text(item.serviceNumber) },
            headlineContent = { Text("${item.brand} ${item.model}") },
            supportingContent = {
                Text("${item.customerName} • ${formatDate(item.createdAt)}")
            },
            trailingContent = {
                Column(horizontalAlignment = Alignment.End) {
                    StatusBadge(item.status)
                    if (item.balanceDue > 0) {
                        Text(
                            text = "Sisa ${formatRupiah(item.balanceDue)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        )
        HorizontalDivider()
    }
}

@Composable
private fun CenteredMessage(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null) {
            TextButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}
