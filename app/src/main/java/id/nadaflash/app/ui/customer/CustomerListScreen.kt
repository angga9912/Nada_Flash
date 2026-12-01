package id.nadaflash.app.ui.customer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import id.nadaflash.app.data.local.relation.CustomerListItem
import id.nadaflash.app.ui.common.formatDate

/** Tab "Pelanggan": daftar berhalaman + pencarian nama / nomor HP. */
@Composable
fun CustomerListScreen(
    onOpenCustomer: (Long) -> Unit,
    onAddCustomer: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CustomerListViewModel = hiltViewModel()
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val customers = viewModel.customers.collectAsLazyPagingItems()

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Pelanggan",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f)
            )
            FilledTonalButton(onClick = onAddCustomer) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Tambah")
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = viewModel::onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            singleLine = true,
            placeholder = { Text("Cari nama atau nomor HP") },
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

        val refreshState = customers.loadState.refresh
        when {
            refreshState is LoadState.Error -> {
                CenteredMessage(
                    message = "Gagal memuat daftar pelanggan.",
                    actionLabel = "Coba lagi",
                    onAction = { customers.retry() }
                )
            }

            refreshState is LoadState.Loading && customers.itemCount == 0 -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            customers.itemCount == 0 -> {
                CenteredMessage(
                    message = if (query.isBlank()) {
                        "Belum ada pelanggan.\nPelanggan otomatis tersimpan saat Anda menerima service,\natau tambahkan lewat tombol Tambah."
                    } else {
                        "Tidak ada pelanggan yang cocok dengan \"$query\"."
                    }
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    // Ruang di bawah agar baris terakhir tidak tertutup tombol "Service Baru".
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(
                        count = customers.itemCount,
                        key = customers.itemKey { it.id }
                    ) { index ->
                        val item = customers[index]
                        if (item != null) {
                            CustomerRow(item = item, onClick = { onOpenCustomer(item.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerRow(item: CustomerListItem, onClick: () -> Unit) {
    Column(modifier = Modifier.clickable(onClick = onClick)) {
        val phoneText = item.phone.ifEmpty { "Tanpa nomor HP" }
        val countText = if (item.serviceCount == 0) "Belum ada service" else "${item.serviceCount} service"
        ListItem(
            headlineContent = { Text(item.name) },
            supportingContent = { Text("$phoneText • $countText") },
            trailingContent = {
                item.lastServiceAt?.let { lastServiceAt ->
                    Text(
                        text = formatDate(lastServiceAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
