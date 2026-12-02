package id.nadaflash.app.ui.customer

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.nadaflash.app.data.local.entity.CustomerEntity
import id.nadaflash.app.data.local.relation.ServiceListItem
import id.nadaflash.app.domain.util.PhoneNumber
import id.nadaflash.app.ui.common.StatusBadge
import id.nadaflash.app.ui.common.formatDate
import id.nadaflash.app.ui.common.formatRupiah

/** Detail pelanggan: kontak, tombol telepon / WhatsApp, ubah, hapus, dan riwayat service. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onNewService: (Long) -> Unit,
    onOpenService: (Long) -> Unit,
    viewModel: CustomerDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                CustomerDetailEvent.Deleted -> onBack()
                CustomerDetailEvent.CannotDelete -> snackbarHostState.showSnackbar(
                    "Tidak bisa dihapus: pelanggan masih punya riwayat service."
                )
            }
        }
    }

    val customer = state.customer

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detail Pelanggan") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    if (customer != null) {
                        IconButton(onClick = { onEdit(customer.id) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Ubah pelanggan")
                        }
                    }
                },
                // Inset status bar sudah ditangani Scaffold di NadaFlashRoot.
                windowInsets = WindowInsets(0, 0, 0, 0)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        when {
            state.isLoading -> Box(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            customer == null -> Box(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) { Text("Pelanggan tidak ditemukan.") }

            else -> LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { ContactCard(customer = customer) }

                item {
                    Button(
                        onClick = { onNewService(customer.id) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Build, contentDescription = null)
                        Text("Service baru untuk pelanggan ini", modifier = Modifier.padding(start = 8.dp))
                    }
                }

                item {
                    DeleteSection(
                        canDelete = state.services.isEmpty(),
                        onDelete = { showDeleteDialog = true }
                    )
                }

                item {
                    Text(
                        text = "Riwayat Service (${state.services.size})",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                if (state.services.isEmpty()) {
                    item {
                        Text(
                            text = "Belum ada service untuk pelanggan ini.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(items = state.services, key = { it.id }) { service ->
                        ServiceHistoryRow(service, onClick = { onOpenService(service.id) })
                    }
                }
            }
        }
    }

    if (showDeleteDialog && customer != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Hapus pelanggan?") },
            text = { Text("\"${customer.name}\" akan dihapus permanen.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    viewModel.delete()
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun ContactCard(customer: CustomerEntity) {
    val context = LocalContext.current
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(customer.name, style = MaterialTheme.typography.titleLarge)
            Text(
                text = customer.phone.ifEmpty { "Tanpa nomor HP" },
                style = MaterialTheme.typography.bodyLarge
            )
            customer.notes?.let { notes ->
                Text(
                    text = notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (customer.phone.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { context.openDialer(customer.phone) }) {
                        Icon(Icons.Filled.Call, contentDescription = null)
                        Text("Telepon", modifier = Modifier.padding(start = 8.dp))
                    }
                    Button(onClick = { context.openWhatsApp(customer.phone) }) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                        Text("WhatsApp", modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun DeleteSection(canDelete: Boolean, onDelete: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedButton(onClick = onDelete, enabled = canDelete) {
            Icon(Icons.Filled.Delete, contentDescription = null)
            Text("Hapus pelanggan", modifier = Modifier.padding(start = 8.dp))
        }
        if (!canDelete) {
            Text(
                text = "Tidak bisa dihapus karena sudah punya riwayat service.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ServiceHistoryRow(service: ServiceListItem, onClick: () -> Unit) {
    Column(modifier = Modifier.clickable(onClick = onClick)) {
        ListItem(
            overlineContent = { Text(service.serviceNumber) },
            headlineContent = { Text("${service.brand} ${service.model}") },
            supportingContent = {
                Text("${formatDate(service.createdAt)} • ${formatRupiah(service.totalCost)}")
            },
            trailingContent = { StatusBadge(service.status) }
        )
        HorizontalDivider()
    }
}

private fun Context.openDialer(phone: String) {
    runCatching {
        startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null)))
    }
}

private fun Context.openWhatsApp(phone: String) {
    runCatching {
        val link = Uri.parse("https://wa.me/${PhoneNumber.toWhatsApp(phone)}")
        startActivity(Intent(Intent.ACTION_VIEW, link))
    }
}
