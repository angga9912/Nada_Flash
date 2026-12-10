package id.nadaflash.app.ui.service

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import id.nadaflash.app.data.local.entity.ServicePartEntity
import id.nadaflash.app.data.local.entity.SparepartEntity
import id.nadaflash.app.domain.model.PaymentMethod
import id.nadaflash.app.domain.model.PaymentType
import id.nadaflash.app.domain.model.ServiceStatus
import id.nadaflash.app.domain.util.DateInput
import id.nadaflash.app.domain.util.PaymentRules
import id.nadaflash.app.domain.util.ServicePartRules
import id.nadaflash.app.ui.common.formatDate
import id.nadaflash.app.ui.common.formatRupiah
import id.nadaflash.app.ui.stock.digitsOnly
import id.nadaflash.app.ui.stock.supporting
import id.nadaflash.app.ui.stock.toCount
import id.nadaflash.app.ui.stock.toRupiah
import kotlinx.coroutines.delay

private const val SEARCH_DELAY_MS = 200L

/** Dialog konfirmasi umum (hapus pembayaran, lepas sparepart). */
@Composable
internal fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

/**
 * Dialog pasang sparepart: pilih dari stok (otomatis mengurangi stok) atau catat "beli luar"
 * (hanya ikut tagihan dan laba). [search] mencari sparepart aktif untuk daftar pilihan.
 */
@Composable
internal fun AddPartDialog(
    search: suspend (String) -> List<SparepartEntity>,
    onDismiss: () -> Unit,
    onAddFromStock: (sparepartId: Long, quantity: Int, sellPrice: Long) -> Unit,
    onAddExternal: (name: String, quantity: Int, buyPrice: Long, sellPrice: Long) -> Unit
) {
    var fromStock by remember { mutableStateOf(true) }

    // Dari stok
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<SparepartEntity>>(emptyList()) }
    var selected by remember { mutableStateOf<SparepartEntity?>(null) }
    var quantity by remember { mutableStateOf("1") }
    var sellPrice by remember { mutableStateOf("") }

    // Beli luar
    var name by remember { mutableStateOf("") }
    var externalQuantity by remember { mutableStateOf("1") }
    var buyPrice by remember { mutableStateOf("") }
    var externalSellPrice by remember { mutableStateOf("") }

    LaunchedEffect(query) {
        if (query.isNotEmpty()) delay(SEARCH_DELAY_MS)
        results = search(query)
    }

    val picked = selected
    val qty = quantity.toCount()
    val price = sellPrice.toRupiah()
    val externalQty = externalQuantity.toCount()

    val canConfirm = if (fromStock) {
        picked != null && qty in 1..picked.stock && sellPrice.isNotEmpty()
    } else {
        name.isNotBlank() &&
            externalQty in 1..ServicePartRules.MAX_QUANTITY &&
            externalSellPrice.isNotEmpty()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pasang Sparepart") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = fromStock,
                        onClick = { fromStock = true },
                        label = { Text("Dari stok") }
                    )
                    FilterChip(
                        selected = !fromStock,
                        onClick = { fromStock = false },
                        label = { Text("Beli luar") }
                    )
                }

                if (fromStock) {
                    if (picked == null) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Cari nama, kategori, atau tipe HP") },
                            singleLine = true
                        )
                        if (results.isEmpty()) {
                            Text(
                                text = "Tidak ada sparepart yang cocok. Tambahkan di tab Stok, atau pakai \"Beli luar\".",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        results.forEach { part ->
                            PickerRow(
                                part = part,
                                onClick = {
                                    selected = part
                                    quantity = "1"
                                    sellPrice = part.sellPrice.toString()
                                }
                            )
                            HorizontalDivider()
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(picked.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Stok ${picked.stock} • Harga beli ${formatRupiah(picked.buyPrice)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { selected = null }) { Text("Ganti") }
                        }
                        OutlinedTextField(
                            value = quantity,
                            onValueChange = { quantity = it.digitsOnly(4) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Jumlah") },
                            singleLine = true,
                            isError = qty > picked.stock,
                            supportingText = supporting(
                                if (qty > picked.stock) "Stok hanya tersisa ${picked.stock}." else null
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        OutlinedTextField(
                            value = sellPrice,
                            onValueChange = { sellPrice = it.digitsOnly(12) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Harga jual per unit (Rp)") },
                            singleLine = true,
                            supportingText = supporting(
                                if (sellPrice.isNotEmpty()) formatRupiah(price) else null
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        if (qty > 0 && sellPrice.isNotEmpty()) {
                            Text(
                                text = "Subtotal ${formatRupiah(qty * price)} • stok menjadi ${(picked.stock - qty).coerceAtLeast(0)}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Nama sparepart *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                    )
                    OutlinedTextField(
                        value = externalQuantity,
                        onValueChange = { externalQuantity = it.digitsOnly(4) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Jumlah") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = buyPrice,
                        onValueChange = { buyPrice = it.digitsOnly(12) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Harga beli per unit (Rp)") },
                        singleLine = true,
                        supportingText = supporting("Untuk menghitung laba. Boleh dikosongkan."),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = externalSellPrice,
                        onValueChange = { externalSellPrice = it.digitsOnly(12) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Harga jual per unit (Rp) *") },
                        singleLine = true,
                        supportingText = supporting(
                            if (externalSellPrice.isNotEmpty()) formatRupiah(externalSellPrice.toRupiah()) else null
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Text(
                        text = "Tidak mengurangi stok. Ikut dihitung di tagihan dan laba service ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canConfirm,
                onClick = {
                    if (fromStock) {
                        if (picked != null) onAddFromStock(picked.id, qty, price)
                    } else {
                        onAddExternal(name, externalQty, buyPrice.toRupiah(), externalSellPrice.toRupiah())
                    }
                }
            ) { Text("Pasang") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun PickerRow(part: SparepartEntity, onClick: () -> Unit) {
    val available = part.stock > 0
    val details = listOfNotNull(
        part.category.takeIf { it.isNotEmpty() },
        part.compatibility
    ).joinToString(" • ")
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = available, onClick = onClick)
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = part.name,
            style = MaterialTheme.typography.bodyLarge,
            color = if (available) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (details.isNotEmpty()) {
            Text(
                text = details,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = if (available) {
                "Stok ${part.stock} • Jual ${formatRupiah(part.sellPrice)}"
            } else {
                "Stok habis"
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (available) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
        )
    }
}

/**
 * Dialog ubah jumlah dan harga jual satu sparepart terpasang, atau melepasnya.
 * [canEdit] / [canRemove] mengikuti status service.
 */
@Composable
internal fun EditPartDialog(
    part: ServicePartEntity,
    canEdit: Boolean,
    canRemove: Boolean,
    onDismiss: () -> Unit,
    onSave: (quantity: Int, sellPrice: Long) -> Unit,
    onRemove: () -> Unit
) {
    var quantity by remember(part.id) { mutableStateOf(part.quantity.toString()) }
    var sellPrice by remember(part.id) { mutableStateOf(part.sellPrice.toString()) }
    var confirmRemove by remember { mutableStateOf(false) }

    val qty = quantity.toCount()
    val price = sellPrice.toRupiah()
    val valid = qty in 1..ServicePartRules.MAX_QUANTITY && sellPrice.isNotEmpty()
    val changed = qty != part.quantity || price != part.sellPrice
    val fromStock = part.sparepartId != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(part.name) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Harga beli ${formatRupiah(part.buyPrice)} (disalin saat dipasang)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (fromStock) {
                        "Dari stok: mengubah jumlah ikut mengubah stok."
                    } else {
                        "Beli luar: tidak memengaruhi stok."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it.digitsOnly(4) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = canEdit,
                    label = { Text("Jumlah") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = sellPrice,
                    onValueChange = { sellPrice = it.digitsOnly(12) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = canEdit,
                    label = { Text("Harga jual per unit (Rp)") },
                    singleLine = true,
                    supportingText = supporting(
                        if (sellPrice.isNotEmpty()) formatRupiah(price) else null
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                if (qty > 0 && sellPrice.isNotEmpty()) {
                    Text(
                        text = "Subtotal ${formatRupiah(qty * price)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (canRemove) {
                    TextButton(onClick = { confirmRemove = true }) {
                        Text("Lepas dari service", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canEdit && valid && changed,
                onClick = { onSave(qty, price) }
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )

    if (confirmRemove) {
        ConfirmDialog(
            title = "Lepas sparepart?",
            message = if (fromStock) {
                "${part.name} dilepas dari service ini dan ${part.quantity} stok dikembalikan."
            } else {
                "${part.name} (beli luar) dihapus dari tagihan service ini."
            },
            confirmLabel = "Lepas",
            onConfirm = {
                confirmRemove = false
                onRemove()
            },
            onDismiss = { confirmRemove = false }
        )
    }
}

/**
 * Dialog catat pembayaran: jenis (DP / pelunasan / pengembalian), metode, nominal, tanggal,
 * dan catatan. Pelunasan terisi sisa tagihan; pengembalian dibatasi uang yang sudah diterima.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PaymentDialog(
    status: ServiceStatus,
    totalPaid: Long,
    balanceDue: Long,
    onDismiss: () -> Unit,
    onConfirm: (
        type: PaymentType,
        method: PaymentMethod,
        amount: Long,
        paidAt: Long?,
        note: String
    ) -> Unit
) {
    val now = remember { System.currentTimeMillis() }
    val initialType = remember { PaymentRules.defaultType(status) }

    var type by remember { mutableStateOf(initialType) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var amount by remember {
        mutableStateOf(amountText(PaymentRules.suggestedAmount(initialType, balanceDue)))
    }
    var amountTouched by remember { mutableStateOf(false) }
    var pickedDate by remember { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }

    val value = amount.toRupiah()
    val paidAt = pickedDate?.let { DateInput.atTimeOf(it, now) }
    val future = paidAt != null && paidAt > now + PaymentRules.FUTURE_TOLERANCE_MILLIS
    val maxRefund = PaymentRules.maxRefund(totalPaid)
    val refundTooMuch = type == PaymentType.REFUND && value > maxRefund
    val excess = if (type == PaymentType.SETTLEMENT) PaymentRules.settlementExcess(value, balanceDue) else 0L
    val canConfirm = value > 0 && !future && !refundTooMuch

    val hint: String? = when {
        type == PaymentType.REFUND && refundTooMuch ->
            "Melebihi uang yang sudah diterima (maksimal ${formatRupiah(maxRefund)})."
        type == PaymentType.REFUND -> "Maksimal ${formatRupiah(maxRefund)} (uang yang sudah diterima)."
        type == PaymentType.SETTLEMENT && excess > 0 ->
            "Melebihi sisa tagihan sebesar ${formatRupiah(excess)}. Pastikan nominalnya benar."
        type == PaymentType.SETTLEMENT && balanceDue > 0 -> "Sisa tagihan ${formatRupiah(balanceDue)}."
        type == PaymentType.SETTLEMENT -> "Tidak ada sisa tagihan (biaya belum diisi, atau sudah lunas)."
        amount.isNotEmpty() -> formatRupiah(value)
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catat Pembayaran") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaymentType.entries.forEach { option ->
                        FilterChip(
                            selected = type == option,
                            onClick = {
                                type = option
                                if (!amountTouched) {
                                    amount = amountText(PaymentRules.suggestedAmount(option, balanceDue))
                                }
                            },
                            label = { Text(option.label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaymentMethod.entries.forEach { option ->
                        FilterChip(
                            selected = method == option,
                            onClick = { method = option },
                            label = { Text(option.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = amount,
                    onValueChange = {
                        amount = it.digitsOnly(12)
                        amountTouched = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Nominal (Rp)") },
                    singleLine = true,
                    isError = refundTooMuch,
                    supportingText = supporting(hint),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Tanggal: ${formatDate(paidAt ?: now)}",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { showDatePicker = true }) { Text("Ubah") }
                }
                if (future) {
                    Text(
                        text = "Tanggal tidak boleh di masa depan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Catatan (opsional)") },
                    minLines = 2,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = canConfirm,
                onClick = {
                    onConfirm(type, method, value, if (pickedDate != null) paidAt else null, note)
                }
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateInput.toPickerMillis(paidAt ?: now)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { pickedDate = it }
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
}

private fun amountText(value: Long): String = if (value > 0) value.toString() else ""
