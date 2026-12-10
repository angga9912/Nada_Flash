package id.nadaflash.app.ui.stock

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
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
import id.nadaflash.app.data.local.entity.SparepartEntity
import id.nadaflash.app.domain.model.StockLevel
import id.nadaflash.app.ui.common.formatRupiah

/** Tab "Stok": daftar sparepart berhalaman, pencarian, dan filter stok menipis. */
@Composable
fun StockListScreen(
    onOpenSparepart: (Long) -> Unit,
    onAddSparepart: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StockListViewModel = hiltViewModel()
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val lowOnly by viewModel.lowOnly.collectAsStateWithLifecycle()
    val lowCount by viewModel.lowCount.collectAsStateWithLifecycle()
    val spareparts = viewModel.items.collectAsLazyPagingItems()

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Stok",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f)
            )
            FilledTonalButton(onClick = onAddSparepart) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Tambah")
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = viewModel::onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
            singleLine = true,
            placeholder = { Text("Cari nama, kategori, atau tipe HP") },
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !lowOnly,
                onClick = { viewModel.onLowOnlyChange(false) },
                label = { Text("Semua") }
            )
            FilterChip(
                selected = lowOnly,
                onClick = { viewModel.onLowOnlyChange(true) },
                label = { Text("Perlu restock ($lowCount)") }
            )
        }

        val refreshState = spareparts.loadState.refresh
        when {
            refreshState is LoadState.Error -> {
                CenteredMessage(
                    message = "Gagal memuat daftar stok.",
                    actionLabel = "Coba lagi",
                    onAction = { spareparts.retry() }
                )
            }

            refreshState is LoadState.Loading && spareparts.itemCount == 0 -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            spareparts.itemCount == 0 -> {
                CenteredMessage(
                    message = when {
                        query.isNotBlank() -> "Tidak ada sparepart yang cocok dengan \"$query\"."
                        lowOnly -> "Tidak ada sparepart yang menipis. Stok aman."
                        else -> "Belum ada sparepart.\nTambahkan lewat tombol Tambah, lalu catat barang masuk di halaman detailnya."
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
                        count = spareparts.itemCount,
                        key = spareparts.itemKey { it.id }
                    ) { index ->
                        val item = spareparts[index]
                        if (item != null) {
                            SparepartRow(item = item, onClick = { onOpenSparepart(item.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SparepartRow(item: SparepartEntity, onClick: () -> Unit) {
    Column(modifier = Modifier.clickable(onClick = onClick)) {
        val details = listOfNotNull(
            item.category.takeIf { it.isNotEmpty() },
            item.compatibility
        ).joinToString(" • ")
        ListItem(
            headlineContent = { Text(item.name, maxLines = 2) },
            supportingContent = {
                Column {
                    if (details.isNotEmpty()) {
                        Text(details, maxLines = 1)
                    }
                    Text("Jual ${formatRupiah(item.sellPrice)}")
                }
            },
            trailingContent = {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${item.stock}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    val level = StockLevel.of(item.stock, item.minStock)
                    if (level != StockLevel.OK) {
                        StockLevelBadge(level)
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
