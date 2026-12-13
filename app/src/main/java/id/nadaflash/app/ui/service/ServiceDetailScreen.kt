package id.nadaflash.app.ui.service

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.nadaflash.app.data.local.entity.PaymentEntity
import id.nadaflash.app.data.local.entity.ServiceLogEntity
import id.nadaflash.app.data.local.entity.ServiceOrderEntity
import id.nadaflash.app.data.local.entity.ServicePartEntity
import id.nadaflash.app.data.local.entity.ServicePhotoEntity
import id.nadaflash.app.data.local.relation.ServiceOrderDetail
import id.nadaflash.app.domain.model.ScreenLockType
import id.nadaflash.app.domain.model.ServiceLogType
import id.nadaflash.app.domain.receipt.ReceiptKind
import id.nadaflash.app.domain.util.ServicePartRules
import id.nadaflash.app.ui.common.PhotoImage
import id.nadaflash.app.ui.common.StatusBadge
import id.nadaflash.app.ui.common.formatDate
import id.nadaflash.app.ui.common.formatDateTime
import id.nadaflash.app.ui.common.formatRupiah
import id.nadaflash.app.ui.common.openWhatsAppChat
import id.nadaflash.app.ui.common.shareFile
import id.nadaflash.app.ui.common.viewFile
import id.nadaflash.app.domain.receipt.ReceiptDefaults
import id.nadaflash.app.ui.print.rememberBluetoothPermissionRequest

/**
 * Detail satu service: ringkasan, ganti status, catatan, biaya + garansi, sparepart (stok ikut
 * berkurang), pembayaran, foto, kunci layar, pesan WhatsApp, dan riwayat.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceDetailScreen(
    onBack: () -> Unit,
    onOpenShopProfile: () -> Unit,
    onOpenPrinterSettings: () -> Unit,
    viewModel: ServiceDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentState by rememberUpdatedState(state)
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showStatusDialog by rememberSaveable { mutableStateOf(false) }
    var showNoteDialog by rememberSaveable { mutableStateOf(false) }
    var showBillingDialog by rememberSaveable { mutableStateOf(false) }
    var previewPhoto by remember { mutableStateOf<ServicePhotoEntity?>(null) }
    var showAddPart by rememberSaveable { mutableStateOf(false) }
    var showPayment by rememberSaveable { mutableStateOf(false) }
    var showReceipt by rememberSaveable { mutableStateOf(false) }
    var pendingPrintKind by remember { mutableStateOf<ReceiptKind?>(null) }
    var editingPart by remember { mutableStateOf<ServicePartEntity?>(null) }
    var deletingPayment by remember { mutableStateOf<PaymentEntity?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        viewModel.onCameraResult(saved)
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
        viewModel.addPhotos(uris)
    }
    val requestPrintPermission = rememberBluetoothPermissionRequest { granted ->
        val kind = pendingPrintKind
        pendingPrintKind = null
        if (!granted) {
            viewModel.onBluetoothDenied()
        } else if (kind != null) {
            viewModel.printReceipt(kind)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ServiceDetailEvent.Message -> snackbarHostState.showSnackbar(event.text)
                is ServiceDetailEvent.StatusChanged -> {
                    val canNotify = currentState.detail?.customer?.phone?.isNotBlank() == true
                    val result = snackbarHostState.showSnackbar(
                        message = "Status diubah ke ${event.status.label}.",
                        actionLabel = if (canNotify) "Kabari WA" else null,
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.openWhatsApp(event.status)
                }
                is ServiceDetailEvent.OpenFile -> {
                    val opened = if (event.share) {
                        context.shareFile(event.uri, event.mimeType, "Bagikan ${event.fileName}")
                    } else {
                        context.viewFile(event.uri, event.mimeType)
                    }
                    if (!opened) {
                        snackbarHostState.showSnackbar(
                            if (event.share) {
                                "Tidak ada aplikasi untuk membagikan berkas ini."
                            } else {
                                "Tidak ada aplikasi yang bisa membuka berkas ini. Coba Bagikan."
                            }
                        )
                    }
                }
                ServiceDetailEvent.PrinterNotSet -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "Printer thermal belum dipilih.",
                        actionLabel = "Pengaturan",
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) onOpenPrinterSettings()
                }
            }
        }
    }

    val detail = state.detail

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(detail?.order?.serviceNumber ?: "Detail Service") },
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
        Box(modifier = Modifier
            .padding(padding)
            .fillMaxSize()) {
            when {
                state.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))

                detail == null -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Service tidak ditemukan.", style = MaterialTheme.typography.bodyLarge)
                    TextButton(onClick = onBack) { Text("Kembali") }
                }

                else -> {
                    DetailContent(
                        detail = detail,
                        state = state,
                        onChangeStatus = { showStatusDialog = true },
                        onAddNote = { showNoteDialog = true },
                        onWhatsApp = { viewModel.openWhatsApp() },
                        onReceipt = { showReceipt = true },
                        onEditBilling = { showBillingDialog = true },
                        onAddPart = { showAddPart = true },
                        onOpenPart = { editingPart = it },
                        onAddPayment = { showPayment = true },
                        onDeletePayment = { deletingPayment = it },
                        onRevealLock = viewModel::revealScreenLock,
                        onHideLock = viewModel::hideScreenLock,
                        onTakePhoto = { cameraLauncher.launch(viewModel.prepareCameraUri()) },
                        onPickPhotos = {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onOpenPhoto = { previewPhoto = it },
                        resolvePhoto = viewModel::photoFile
                    )
                    if (state.isBusy) {
                        LinearProgressIndicator(modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter))
                    }
                }
            }
        }
    }

    if (detail != null) {
        if (showStatusDialog) {
            StatusDialog(
                order = detail.order,
                partsTotal = detail.partsTotal,
                totalPaid = detail.totalPaid,
                balanceDue = detail.balanceDue,
                defaultWarrantyDays = state.defaultWarrantyDays,
                onDismiss = { showStatusDialog = false },
                onConfirm = { status, note, billing ->
                    showStatusDialog = false
                    viewModel.changeStatus(status, note, billing)
                }
            )
        }
        if (showNoteDialog) {
            NoteDialog(
                onDismiss = { showNoteDialog = false },
                onSave = { note ->
                    showNoteDialog = false
                    viewModel.addNote(note)
                }
            )
        }
        if (showBillingDialog) {
            BillingDialog(
                order = detail.order,
                partsTotal = detail.partsTotal,
                defaultWarrantyDays = state.defaultWarrantyDays,
                onDismiss = { showBillingDialog = false },
                onSave = { billing ->
                    showBillingDialog = false
                    viewModel.updateBilling(billing)
                }
            )
        }
        if (showAddPart) {
            AddPartDialog(
                search = viewModel::searchSpareparts,
                onDismiss = { showAddPart = false },
                onAddFromStock = { sparepartId, quantity, sellPrice ->
                    showAddPart = false
                    viewModel.addPartFromStock(sparepartId, quantity, sellPrice)
                },
                onAddExternal = { name, quantity, buyPrice, sellPrice ->
                    showAddPart = false
                    viewModel.addExternalPart(name, quantity, buyPrice, sellPrice)
                }
            )
        }
        editingPart?.let { part ->
            EditPartDialog(
                part = part,
                canEdit = ServicePartRules.canAdd(detail.order.status),
                canRemove = ServicePartRules.canRemove(detail.order.status),
                onDismiss = { editingPart = null },
                onSave = { quantity, sellPrice ->
                    editingPart = null
                    viewModel.updatePart(part.id, quantity, sellPrice)
                },
                onRemove = {
                    editingPart = null
                    viewModel.removePart(part)
                }
            )
        }
        if (showReceipt) {
            ReceiptDialog(
                defaultKind = ReceiptDefaults.kindFor(detail.order.status),
                onDismiss = { showReceipt = false },
                onOpenShopProfile = {
                    showReceipt = false
                    onOpenShopProfile()
                },
                onOpenPrinterSettings = {
                    showReceipt = false
                    onOpenPrinterSettings()
                },
                onPrint = { kind ->
                    showReceipt = false
                    pendingPrintKind = kind
                    requestPrintPermission()
                },
                onConfirm = { kind, format, share ->
                    showReceipt = false
                    viewModel.exportReceipt(kind, format, share)
                }
            )
        }
        if (showPayment) {
            PaymentDialog(
                status = detail.order.status,
                totalPaid = detail.totalPaid,
                balanceDue = detail.balanceDue,
                onDismiss = { showPayment = false },
                onConfirm = { type, method, amount, paidAt, note ->
                    showPayment = false
                    viewModel.recordPayment(type, method, amount, paidAt, note)
                }
            )
        }
        deletingPayment?.let { payment ->
            ConfirmDialog(
                title = "Hapus pembayaran?",
                message = "${payment.type.label} ${formatRupiah(kotlin.math.abs(payment.amount))} " +
                    "(${payment.method.label}, ${formatDate(payment.paidAt)}) akan dihapus dari catatan.",
                confirmLabel = "Hapus",
                onConfirm = {
                    deletingPayment = null
                    viewModel.removePayment(payment)
                },
                onDismiss = { deletingPayment = null }
            )
        }
        state.whatsApp?.let { draft ->
            WhatsAppDialog(
                draft = draft,
                onTemplateChange = viewModel::onWhatsAppTemplateChange,
                onTextChange = viewModel::onWhatsAppTextChange,
                onDismiss = viewModel::closeWhatsApp,
                onSend = {
                    val opened = context.openWhatsAppChat(detail.customer.phone, draft.message)
                    if (opened) {
                        viewModel.closeWhatsApp()
                    } else {
                        viewModel.reportMessage("WhatsApp tidak bisa dibuka. Periksa nomor HP pelanggan.")
                    }
                }
            )
        }
    }

    previewPhoto?.let { photo ->
        PhotoPreviewDialog(
            photo = photo,
            file = viewModel.photoFile(photo),
            onDismiss = { previewPhoto = null },
            onDelete = {
                previewPhoto = null
                viewModel.deletePhoto(photo)
            }
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Isi layar
// ---------------------------------------------------------------------------------------------

@Composable
private fun DetailContent(
    detail: ServiceOrderDetail,
    state: ServiceDetailUiState,
    onChangeStatus: () -> Unit,
    onAddNote: () -> Unit,
    onWhatsApp: () -> Unit,
    onReceipt: () -> Unit,
    onEditBilling: () -> Unit,
    onAddPart: () -> Unit,
    onOpenPart: (ServicePartEntity) -> Unit,
    onAddPayment: () -> Unit,
    onDeletePayment: (PaymentEntity) -> Unit,
    onRevealLock: () -> Unit,
    onHideLock: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickPhotos: () -> Unit,
    onOpenPhoto: (ServicePhotoEntity) -> Unit,
    resolvePhoto: (ServicePhotoEntity) -> java.io.File
) {
    val hasPhone = detail.customer.phone.isNotBlank()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SummaryCard(detail) }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onChangeStatus, modifier = Modifier.fillMaxWidth()) {
                    Text("Ubah Status")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onAddNote, modifier = Modifier.weight(1f)) {
                        Text("Tambah Catatan")
                    }
                    OutlinedButton(onClick = onWhatsApp, enabled = hasPhone, modifier = Modifier.weight(1f)) {
                        Text("WhatsApp")
                    }
                }
                OutlinedButton(onClick = onReceipt, modifier = Modifier.fillMaxWidth()) {
                    Text("Nota & Tanda Terima")
                }
            }
        }

        item { CustomerCard(detail) }
        item { DeviceCard(detail.order, state.screenLock, onRevealLock, onHideLock) }
        item { BillingCard(detail, onEditBilling) }
        item {
            PartsCard(
                parts = state.parts,
                partsTotal = detail.partsTotal,
                status = detail.order.status,
                canAdd = ServicePartRules.canAdd(detail.order.status),
                canRemove = ServicePartRules.canRemove(detail.order.status),
                onAdd = onAddPart,
                onOpen = onOpenPart
            )
        }
        item {
            PaymentsCard(
                payments = state.payments,
                totalPaid = detail.totalPaid,
                balanceDue = detail.balanceDue,
                onAdd = onAddPayment,
                onDelete = onDeletePayment
            )
        }

        item {
            PhotosSection(
                photos = state.photos,
                onTakePhoto = onTakePhoto,
                onPickPhotos = onPickPhotos,
                onOpenPhoto = onOpenPhoto,
                resolvePhoto = resolvePhoto
            )
        }

        item {
            Text(
                text = "Riwayat (${state.logs.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        if (state.logs.isEmpty()) {
            item {
                Text(
                    text = "Belum ada riwayat.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(items = state.logs, key = { it.id }) { log -> LogRow(log) }
        }
    }
}

@Composable
private fun SummaryCard(detail: ServiceOrderDetail) {
    val order = detail.order
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${order.brand} ${order.model}", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = order.imei?.let { "IMEI $it" } ?: "IMEI tidak dicatat",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusBadge(order.status)
        }
        InfoRow("Diterima", formatDateTime(order.createdAt))
        order.estimatedDoneAt?.let { InfoRow("Estimasi selesai", formatDate(it)) }
        order.completedAt?.let { InfoRow("Selesai", formatDateTime(it)) }
        order.pickedUpAt?.let { InfoRow("Diambil", formatDateTime(it)) }
        InfoRow("Garansi", warrantyText(order))
    }
}

private fun warrantyText(order: ServiceOrderEntity): String = when {
    order.warrantyEndsAt != null -> "Sampai ${formatDate(order.warrantyEndsAt)}"
    order.warrantyDays > 0 -> "${order.warrantyDays} hari (mulai saat HP diambil)"
    else -> "Tanpa garansi"
}

@Composable
private fun CustomerCard(detail: ServiceOrderDetail) {
    SectionCard {
        SectionTitle("Pelanggan")
        Text(detail.customer.name, style = MaterialTheme.typography.titleMedium)
        Text(
            text = detail.customer.phone.ifBlank { "Tanpa nomor HP" },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DeviceCard(
    order: ServiceOrderEntity,
    screenLock: ScreenLockView,
    onReveal: () -> Unit,
    onHide: () -> Unit
) {
    val accessories = buildList {
        if (order.withCharger) add("Charger")
        if (order.withSimCard) add("Kartu SIM")
        if (order.withMemoryCard) add("Kartu memori")
        if (order.withCase) add("Casing")
        order.accessoriesNote?.let { add(it) }
    }

    SectionCard {
        SectionTitle("Kondisi saat diterima")
        InfoRow("Keluhan", order.complaint)
        InfoRow("Kelengkapan", accessories.joinToString(", ").ifEmpty { "Tidak ada" })
        InfoRow("Kondisi fisik", order.physicalCondition ?: "-")

        if (order.screenLockType != ScreenLockType.NONE) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kunci layar: ${order.screenLockType.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    when {
                        order.screenLockSecret == null -> Text("Tidak diisi", style = MaterialTheme.typography.bodyMedium)
                        screenLock is ScreenLockView.Shown -> Text(
                            text = screenLock.text,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = FontFamily.Monospace
                        )
                        screenLock is ScreenLockView.Unreadable -> Text(
                            text = "Tidak bisa dibuka di HP ini",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        else -> Text("••••••", style = MaterialTheme.typography.titleMedium)
                    }
                }
                if (order.screenLockSecret != null) {
                    if (screenLock is ScreenLockView.Shown) {
                        TextButton(onClick = onHide) { Text("Sembunyikan") }
                    } else if (screenLock is ScreenLockView.Hidden) {
                        TextButton(onClick = onReveal) { Text("Lihat") }
                    }
                }
            }
        }
    }
}

@Composable
private fun BillingCard(detail: ServiceOrderDetail, onEdit: () -> Unit) {
    val order = detail.order
    SectionCard {
        SectionTitle("Biaya & pembayaran")
        InfoRow("Estimasi awal", formatRupiah(order.estimatedCost))
        InfoRow("Biaya jasa", formatRupiah(order.laborCost))
        InfoRow("Sparepart", formatRupiah(detail.partsTotal))
        if (order.discount > 0) InfoRow("Diskon", "-" + formatRupiah(order.discount))
        HorizontalDivider()
        InfoRow("Total tagihan", formatRupiah(detail.totalCost), emphasize = true)
        InfoRow("Sudah dibayar", formatRupiah(detail.totalPaid))
        InfoRow(
            label = "Sisa",
            value = formatRupiah(detail.balanceDue),
            emphasize = true,
            valueColor = if (detail.balanceDue > 0) MaterialTheme.colorScheme.error else Color.Unspecified
        )

        TextButton(onClick = onEdit) { Text("Ubah biaya & garansi") }
    }
}

@Composable
private fun PhotosSection(
    photos: List<ServicePhotoEntity>,
    onTakePhoto: () -> Unit,
    onPickPhotos: () -> Unit,
    onOpenPhoto: (ServicePhotoEntity) -> Unit,
    resolvePhoto: (ServicePhotoEntity) -> java.io.File
) {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Foto (${photos.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onTakePhoto) {
                Icon(Icons.Filled.AddAPhoto, contentDescription = "Ambil foto")
            }
            IconButton(onClick = onPickPhotos) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = "Pilih dari galeri")
            }
        }
        if (photos.isEmpty()) {
            Text(
                text = "Belum ada foto. Foto kondisi HP saat diterima berguna bila ada sengketa.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(items = photos, key = { it.id }) { photo ->
                    PhotoImage(
                        file = resolvePhoto(photo),
                        maxEdgePx = THUMBNAIL_PX,
                        contentDescription = "Foto kondisi HP",
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenPhoto(photo) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoPreviewDialog(
    photo: ServicePhotoEntity,
    file: java.io.File,
    onDismiss: () -> Unit,
    onDelete: () -> Unit
) {
    var confirmDelete by remember(photo.id) { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
            Box(modifier = Modifier.fillMaxSize()) {
                PhotoImage(
                    file = file,
                    maxEdgePx = PREVIEW_PX,
                    contentDescription = "Foto kondisi HP",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = Color.White)
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus foto", tint = Color.White)
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Hapus foto?") },
            text = { Text("Foto ini akan dihapus permanen dari HP.") },
            confirmButton = { TextButton(onClick = onDelete) { Text("Hapus") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun LogRow(log: ServiceLogEntity) {
    val note = log.note
    Column {
        ListItem(
            overlineContent = { Text(formatDateTime(log.createdAt)) },
            headlineContent = {
                Text(
                    if (log.type == ServiceLogType.STATUS_CHANGE) {
                        "Status: ${log.status.label}"
                    } else {
                        "Catatan (${log.status.label})"
                    }
                )
            },
            supportingContent = if (note != null) {
                { Text(note) }
            } else {
                null
            }
        )
        HorizontalDivider()
    }
}

// ---------------------------------------------------------------------------------------------
// Komponen kecil
// ---------------------------------------------------------------------------------------------

@Composable
internal fun SectionCard(content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
internal fun InfoRow(
    label: String,
    value: String,
    emphasize: Boolean = false,
    valueColor: Color = Color.Unspecified
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = if (emphasize) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = valueColor,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

private const val THUMBNAIL_PX = 256
private const val PREVIEW_PX = 1600
