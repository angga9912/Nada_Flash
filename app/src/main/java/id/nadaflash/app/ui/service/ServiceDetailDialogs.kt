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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import id.nadaflash.app.data.local.entity.ServiceOrderEntity
import id.nadaflash.app.domain.model.BillingInput
import id.nadaflash.app.domain.model.ServiceStatus
import id.nadaflash.app.ui.common.formatRupiah

/** Dialog ganti status. Isian biaya muncul hanya saat service pertama kali diselesaikan. */
@Composable
internal fun StatusDialog(
    order: ServiceOrderEntity,
    partsTotal: Long,
    totalPaid: Long,
    balanceDue: Long,
    defaultWarrantyDays: Int,
    onDismiss: () -> Unit,
    onConfirm: (ServiceStatus, String, BillingInput?) -> Unit
) {
    var selected by remember { mutableStateOf<ServiceStatus?>(null) }
    var note by remember { mutableStateOf("") }
    val initialBilling = remember(order.id, defaultWarrantyDays) {
        BillingForm.initial(order, defaultWarrantyDays)
    }
    var billing by remember(initialBilling) { mutableStateOf(initialBilling) }

    val target = selected
    val needsBilling = target != null && needsBillingFor(order, target)
    val billingInput = if (needsBilling) billing.toInput() else null
    val canConfirm = target != null && target != order.status && (!needsBilling || billingInput != null)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ubah Status") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ServiceStatus.entries.forEach { status ->
                    val isCurrent = status == order.status
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isCurrent) { selected = status },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected == status, onClick = null, enabled = !isCurrent)
                        Text(
                            text = if (isCurrent) "${status.label} (sekarang)" else status.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp)
                        )
                    }
                }

                if (needsBilling) {
                    Text(
                        text = "Biaya final & garansi",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    BillingFields(form = billing, partsTotal = partsTotal, onChange = { billing = it })
                }

                if (target == ServiceStatus.PICKED_UP && balanceDue > 0) {
                    Hint("Masih ada sisa pembayaran ${formatRupiah(balanceDue)}.")
                }
                if (target == ServiceStatus.CANCELLED && totalPaid > 0) {
                    Hint(
                        "Sudah ada pembayaran ${formatRupiah(totalPaid)}. Catat pengembalian dana " +
                            "lewat bagian Pembayaran, dan lepas sparepart bila ingin stoknya kembali."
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
                onClick = { target?.let { onConfirm(it, note, billingInput) } }
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

/** Dialog ubah biaya jasa, diskon, dan garansi tanpa mengubah status. */
@Composable
internal fun BillingDialog(
    order: ServiceOrderEntity,
    partsTotal: Long,
    defaultWarrantyDays: Int,
    onDismiss: () -> Unit,
    onSave: (BillingInput) -> Unit
) {
    var form by remember(order.id) { mutableStateOf(BillingForm.initial(order, defaultWarrantyDays)) }
    val input = form.toInput()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Biaya & Garansi") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BillingFields(form = form, partsTotal = partsTotal, onChange = { form = it })
            }
        },
        confirmButton = {
            TextButton(enabled = input != null, onClick = { input?.let(onSave) }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

/** Dialog catatan pengerjaan (masuk ke riwayat tanpa mengubah status). */
@Composable
internal fun NoteDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Catatan") },
        text = {
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Catatan pengerjaan") },
                minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )
        },
        confirmButton = {
            TextButton(enabled = note.isNotBlank(), onClick = { onSave(note) }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

/** Dialog pesan WhatsApp: pilih template, sunting teks, lalu buka WhatsApp. */
@Composable
internal fun WhatsAppDialog(
    draft: WhatsAppDraft,
    onTemplateChange: (ServiceStatus) -> Unit,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kirim WhatsApp") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Template pesan", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ServiceStatus.entries.forEach { status ->
                        FilterChip(
                            selected = status == draft.templateStatus,
                            onClick = { onTemplateChange(status) },
                            label = { Text(status.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = draft.message,
                    onValueChange = onTextChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Pesan") },
                    minLines = 5
                )
                Text(
                    text = "Pesan bisa disunting dulu; WhatsApp akan terbuka dengan teks ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(enabled = draft.message.isNotBlank(), onClick = onSend) { Text("Buka WhatsApp") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

// ---------------------------------------------------------------------------------------------

@Composable
private fun BillingFields(form: BillingForm, partsTotal: Long, onChange: (BillingForm) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = form.laborCost,
            onValueChange = { value -> onChange(form.copy(laborCost = value.digitsOnly(12))) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Biaya jasa (Rp)") },
            singleLine = true,
            supportingText = rupiahHint(form.laborCost),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        OutlinedTextField(
            value = form.discount,
            onValueChange = { value -> onChange(form.copy(discount = value.digitsOnly(12))) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Diskon (Rp)") },
            singleLine = true,
            supportingText = rupiahHint(form.discount),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        OutlinedTextField(
            value = form.warrantyDays,
            onValueChange = { value -> onChange(form.copy(warrantyDays = value.digitsOnly(4))) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Garansi (hari)") },
            singleLine = true,
            supportingText = { Text("0 = tanpa garansi. Mulai berlaku saat HP diambil.") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )

        val input = form.toInput()
        if (input != null) {
            val total = input.laborCost + partsTotal - input.discount
            Text(
                text = if (partsTotal > 0) {
                    "Total tagihan: ${formatRupiah(total)} (termasuk sparepart ${formatRupiah(partsTotal)})"
                } else {
                    "Total tagihan: ${formatRupiah(total)}"
                },
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            Text(
                text = "Periksa isian: garansi maksimal 3650 hari.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.tertiary
    )
}

private fun String.digitsOnly(maxLength: Int): String = filter { it.isDigit() }.take(maxLength)

private fun rupiahHint(digits: String): (@Composable () -> Unit)? =
    if (digits.isNotEmpty()) {
        { Text(formatRupiah(digits.toMoney())) }
    } else {
        null
    }
