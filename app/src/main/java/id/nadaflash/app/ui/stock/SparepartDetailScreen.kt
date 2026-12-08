package id.nadaflash.app.ui.stock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.nadaflash.app.data.local.entity.SparepartEntity
import id.nadaflash.app.data.local.entity.StockMovementEntity
import id.nadaflash.app.data.repository.SparepartRepository
import id.nadaflash.app.domain.model.StockLevel
import id.nadaflash.app.ui.common.formatDateTime
import id.nadaflash.app.ui.common.formatRupiah

/**
 * Detail satu sparepart: ringkasan stok dan harga, Tambah Stok, Koreksi Stok, Ubah, Arsipkan,
 * dan riwayat mutasi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SparepartDetailScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    viewModel: SparepartDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnBack by rememberUpdatedState(onBack)
    val snackbarHostState = remember { SnackbarHostState() }

    var showRestock by rememberSaveable { mutableStateOf(false) }
    var showCorrection by rememberSaveable { mutableStateOf(false) }
    var showArchive by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is SparepartDetailEvent.Message -> snackbarHostState.showSnackbar(event.text)
                SparepartDetailEvent.Archived -> currentOnBack()
            }
        }
    }

    val sparepart = state.sparepart

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(sparepart?.name ?: "Detail Sparepart", maxLines = 1) },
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
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            when {
                state.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))

                sparepart == null -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Sparepart tidak ditemukan.", style = MaterialTheme.typography.bodyLarge)
                    TextButton(onClick = onBack) { Text("Kembali") }
                }

                else -> {
                    DetailContent(
                        sparepart = sparepart,
                        movements = state.movements,
                        onRestock = { showRestock = true },
                        onCorrect = { showCorrection = true },
                        onEdit = { onEdit(sparepart.id) },
                        onArchive = { showArchive = true }
                    )
                    if (state.isBusy) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                        )
                    }
                }
            }
        }
    }

    if (sparepart != null) {
        if (showRestock) {
            RestockDialog(
                sparepart = sparepart,
                onDismiss = { showRestock = false },
                onConfirm = { quantity, unitCost, supplier, note ->
                    showRestock = false
                    viewModel.restock(quantity, unitCost, supplier, note)
                }
            )
        }
        if (showCorrection) {
            CorrectionDialog(
                sparepart = sparepart,
                onDismiss = { showCorrection = false },
                onConfirm = { actual, note ->
                    showCorrection = false
                    viewModel.correctStock(actual, note)
                }
            )
        }
        if (showArchive) {
            ArchiveDialog(
                sparepart = sparepart,
                onDismiss = { showArchive = false },
                onConfirm = {
                    showArchive = false
                    viewModel.archive()
                }
            )
        }
    }
}

@Composable
private fun DetailContent(
    sparepart: SparepartEntity,
    movements: List<StockMovementEntity>,
    onRestock: () -> Unit,
    onCorrect: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "summary") { SummaryCard(sparepart) }

        if (sparepart.isActive) {
            item(key = "actions") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onRestock, modifier = Modifier.weight(1f)) {
                            Text("Tambah Stok")
                        }
                        OutlinedButton(onClick = onCorrect, modifier = Modifier.weight(1f)) {
                            Text("Koreksi Stok")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                            Text("Ubah Data")
                        }
                        TextButton(onClick = onArchive, modifier = Modifier.weight(1f)) {
                            Text("Arsipkan", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        } else {
            item(key = "archived") {
                Text(
                    text = "Sparepart ini sudah diarsipkan: tidak tampil di daftar stok, tetapi riwayatnya tetap tersimpan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "history-title") {
            Text(
                text = if (movements.size >= SparepartRepository.MOVEMENT_LIMIT) {
                    "Riwayat stok ($SparepartRepository.MOVEMENT_LIMIT terbaru)"
                } else {
                    "Riwayat stok"
                },
                style = MaterialTheme.typography.titleMedium
            )
        }

        if (movements.isEmpty()) {
            item(key = "history-empty") {
                Text(
                    text = "Belum ada mutasi. Catat barang masuk lewat Tambah Stok.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(movements, key = { it.id }) { movement ->
                MovementRow(movement)
            }
        }
    }
}

@Composable
private fun SummaryCard(sparepart: SparepartEntity) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Stok", style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = "${sparepart.stock}",
                        style = MaterialTheme.typography.displaySmall
                    )
                }
                StockLevelBadge(StockLevel.of(sparepart.stock, sparepart.minStock))
            }
            Text(
                text = "Batas menipis: ${sparepart.minStock}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()

            InfoLine("Kategori", sparepart.category.ifEmpty { "-" })
            InfoLine("Cocok untuk", sparepart.compatibility ?: "-")
            InfoLine("Harga beli", formatRupiah(sparepart.buyPrice))
            InfoLine("Harga jual", formatRupiah(sparepart.sellPrice))
            marginHint(sparepart.buyPrice, sparepart.sellPrice)?.let { hint ->
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.4f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(0.6f)
        )
    }
}

@Composable
private fun MovementRow(movement: StockMovementEntity) {
    val details = listOfNotNull(
        movement.supplier?.let { "Dari $it" },
        movement.unitCost?.let { "Harga beli ${formatRupiah(it)}" },
        movement.note
    )
    Column {
        ListItem(
            headlineContent = { Text(movement.type.label) },
            supportingContent = {
                Column {
                    Text(formatDateTime(movement.createdAt))
                    details.forEach { line -> Text(line) }
                }
            },
            trailingContent = {
                Text(
                    text = signedCount(movement.quantityChange),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (movement.quantityChange >= 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                )
            }
        )
        HorizontalDivider()
    }
}
