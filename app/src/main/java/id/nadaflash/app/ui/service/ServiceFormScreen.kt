package id.nadaflash.app.ui.service

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.nadaflash.app.data.local.entity.CustomerEntity
import id.nadaflash.app.domain.model.PaymentMethod
import id.nadaflash.app.domain.model.ScreenLockType
import id.nadaflash.app.domain.util.DateInput
import id.nadaflash.app.ui.common.formatDate
import id.nadaflash.app.ui.common.formatRupiah

/** Form penerimaan service. [onFinished] dipanggil setelah dialog nomor service ditutup. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceFormScreen(
    onBack: () -> Unit,
    onFinished: () -> Unit,
    viewModel: ServiceFormViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Service Baru") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                // Inset status bar sudah ditangani Scaffold di NadaFlashRoot.
                windowInsets = WindowInsets(0, 0, 0, 0)
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CustomerSection(state = state, viewModel = viewModel)
            DeviceSection(state = state, viewModel = viewModel)
            ConditionSection(state = state, viewModel = viewModel)
            ScreenLockSection(state = state, viewModel = viewModel)
            CostSection(
                state = state,
                viewModel = viewModel,
                onPickDate = { showDatePicker = true }
            )

            state.saveError?.let { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (state.errors.hasError) {
                Text(
                    text = "Lengkapi kolom yang ditandai merah.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Button(
                onClick = viewModel::save,
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (state.isSaving) "Menyimpan…" else "Terima Service")
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.estimatedDoneAt?.let { DateInput.toPickerMillis(it) }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.onEstimatedDoneDatePicked(pickerState.selectedDateMillis)
                    showDatePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    state.received?.let { received ->
        AlertDialog(
            onDismissRequest = onFinished,
            title = { Text("Service diterima") },
            text = { Text("Nomor service:\n${received.serviceNumber}") },
            confirmButton = { TextButton(onClick = onFinished) { Text("Selesai") } }
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Bagian-bagian form
// ---------------------------------------------------------------------------------------------

@Composable
private fun CustomerSection(state: ServiceFormState, viewModel: ServiceFormViewModel) {
    SectionTitle("Pelanggan")
    val selected = state.selectedCustomer

    when {
        selected != null -> SelectedCustomerCard(
            customer = selected,
            onChange = viewModel::onClearCustomer
        )

        state.newCustomerMode -> {
            OutlinedTextField(
                value = state.newCustomerName,
                onValueChange = { value -> viewModel.update { copy(newCustomerName = value) } },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nama pelanggan baru *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                )
            )
            OutlinedTextField(
                value = state.newCustomerPhone,
                onValueChange = { value -> viewModel.update { copy(newCustomerPhone = value) } },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nomor HP / WhatsApp") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next
                )
            )
            TextButton(onClick = { viewModel.onNewCustomerMode(false) }) {
                Text("Pilih dari pelanggan yang sudah ada")
            }
        }

        else -> {
            OutlinedTextField(
                value = state.customerQuery,
                onValueChange = viewModel::onCustomerQueryChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Cari pelanggan (nama / nomor HP)") },
                singleLine = true
            )
            state.customerSuggestions.forEach { customer ->
                Column(modifier = Modifier.clickable { viewModel.onSelectCustomer(customer) }) {
                    ListItem(
                        headlineContent = { Text(customer.name) },
                        supportingContent = { Text(customer.phone.ifEmpty { "Tanpa nomor HP" }) }
                    )
                    HorizontalDivider()
                }
            }
            if (state.customerQuery.isNotBlank() && state.customerSuggestions.isEmpty()) {
                Text(
                    text = "Tidak ada pelanggan yang cocok.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(onClick = { viewModel.onNewCustomerMode(true) }) {
                Text("+ Pelanggan baru")
            }
        }
    }
    FieldError(state.errors.customer)
}

@Composable
private fun SelectedCustomerCard(customer: CustomerEntity, onChange: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(customer.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = customer.phone.ifEmpty { "Tanpa nomor HP" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onChange) { Text("Ganti") }
        }
    }
}

@Composable
private fun DeviceSection(state: ServiceFormState, viewModel: ServiceFormViewModel) {
    SectionTitle("Perangkat")

    OutlinedTextField(
        value = state.brand,
        onValueChange = viewModel::onBrandChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Merek *") },
        singleLine = true,
        isError = state.errors.brand != null,
        supportingText = errorText(state.errors.brand),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Next
        )
    )
    SuggestionRow(
        suggestions = state.brandSuggestions,
        current = state.brand,
        onPick = viewModel::onPickBrand
    )

    OutlinedTextField(
        value = state.model,
        onValueChange = viewModel::onModelChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Tipe / model *") },
        singleLine = true,
        isError = state.errors.model != null,
        supportingText = errorText(state.errors.model),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Next
        )
    )
    SuggestionRow(
        suggestions = state.modelSuggestions,
        current = state.model,
        onPick = viewModel::onPickModel
    )

    OutlinedTextField(
        value = state.imei,
        onValueChange = viewModel::onImeiChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("IMEI (opsional)") },
        singleLine = true,
        isError = state.errors.imei != null,
        supportingText = errorText(state.errors.imei)
            ?: { Text("Ketik *#06# di HP untuk melihat IMEI") },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Next
        )
    )
}

@Composable
private fun ConditionSection(state: ServiceFormState, viewModel: ServiceFormViewModel) {
    SectionTitle("Kelengkapan & kondisi")

    CheckRow("Charger", state.withCharger) { viewModel.update { copy(withCharger = it) } }
    CheckRow("Kartu SIM", state.withSimCard) { viewModel.update { copy(withSimCard = it) } }
    CheckRow("Kartu memori", state.withMemoryCard) { viewModel.update { copy(withMemoryCard = it) } }
    CheckRow("Casing / softcase", state.withCase) { viewModel.update { copy(withCase = it) } }

    OutlinedTextField(
        value = state.accessoriesNote,
        onValueChange = { value -> viewModel.update { copy(accessoriesNote = value) } },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Kelengkapan lain (opsional)") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
    )
    OutlinedTextField(
        value = state.physicalCondition,
        onValueChange = { value -> viewModel.update { copy(physicalCondition = value) } },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Kondisi fisik (opsional)") },
        supportingText = { Text("Mis. retak di sudut kiri atas, lecet di frame") },
        minLines = 2,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
    )
    OutlinedTextField(
        value = state.complaint,
        onValueChange = { value -> viewModel.update { copy(complaint = value) } },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Keluhan *") },
        isError = state.errors.complaint != null,
        supportingText = errorText(state.errors.complaint),
        minLines = 2,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
    )
}

@Composable
private fun ScreenLockSection(state: ServiceFormState, viewModel: ServiceFormViewModel) {
    SectionTitle("Kunci layar (opsional)")

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ScreenLockType.entries.forEach { type ->
            FilterChip(
                selected = state.screenLockType == type,
                onClick = { viewModel.update { copy(screenLockType = type) } },
                label = { Text(type.label) }
            )
        }
    }

    if (state.screenLockType != ScreenLockType.NONE) {
        OutlinedTextField(
            value = state.screenLockSecret,
            onValueChange = { value -> viewModel.update { copy(screenLockSecret = value) } },
            modifier = Modifier.fillMaxWidth(),
            label = {
                Text(
                    if (state.screenLockType == ScreenLockType.PATTERN) {
                        "Pola (mis. 1-2-3-6-9)"
                    } else {
                        state.screenLockType.label
                    }
                )
            },
            singleLine = true,
            supportingText = { Text("Disimpan terenkripsi, hanya terbaca di HP ini") }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CostSection(
    state: ServiceFormState,
    viewModel: ServiceFormViewModel,
    onPickDate: () -> Unit
) {
    SectionTitle("Biaya & DP")

    OutlinedTextField(
        value = state.estimatedCost,
        onValueChange = viewModel::onEstimatedCostChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Estimasi biaya (Rp)") },
        singleLine = true,
        supportingText = rupiahPreview(state.estimatedCost),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Next
        )
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(onClick = onPickDate, modifier = Modifier.weight(1f)) {
            Text(
                state.estimatedDoneAt?.let { "Estimasi selesai: ${formatDate(it)}" }
                    ?: "Pilih estimasi selesai"
            )
        }
        if (state.estimatedDoneAt != null) {
            TextButton(onClick = { viewModel.onEstimatedDoneDatePicked(null) }) { Text("Hapus") }
        }
    }

    OutlinedTextField(
        value = state.downPayment,
        onValueChange = viewModel::onDownPaymentChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("DP / uang muka (Rp)") },
        singleLine = true,
        supportingText = rupiahPreview(state.downPayment),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Done
        )
    )
    if (state.downPayment.toMoney() > 0) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PaymentMethod.entries.forEach { method ->
                FilterChip(
                    selected = state.downPaymentMethod == method,
                    onClick = { viewModel.update { copy(downPaymentMethod = method) } },
                    label = { Text(method.label) }
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Komponen kecil
// ---------------------------------------------------------------------------------------------

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun FieldError(message: String?) {
    if (message != null) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    }
}

/** Teks pendukung merah untuk kolom bermasalah; null bila kolom valid. */
private fun errorText(message: String?): (@Composable () -> Unit)? =
    if (message != null) {
        { Text(message) }
    } else {
        null
    }

/** Pratinjau "Rp 1.500.000" di bawah kolom angka; null bila kolom masih kosong. */
private fun rupiahPreview(digits: String): (@Composable () -> Unit)? =
    if (digits.isNotEmpty()) {
        { Text(formatRupiah(digits.toMoney())) }
    } else {
        null
    }

@Composable
private fun CheckRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = null, modifier = Modifier.padding(end = 12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Baris saran yang bisa digeser; saran yang sama persis dengan isian sekarang disembunyikan. */
@Composable
private fun SuggestionRow(
    suggestions: List<String>,
    current: String,
    onPick: (String) -> Unit
) {
    val visible = suggestions.filterNot { it.equals(current.trim(), ignoreCase = true) }
    if (visible.isEmpty()) return
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        items(visible) { suggestion ->
            SuggestionChip(onClick = { onPick(suggestion) }, label = { Text(suggestion) })
        }
    }
}
