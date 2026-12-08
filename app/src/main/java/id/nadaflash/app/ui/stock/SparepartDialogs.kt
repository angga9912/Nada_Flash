package id.nadaflash.app.ui.stock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import id.nadaflash.app.data.local.entity.SparepartEntity
import id.nadaflash.app.ui.common.formatRupiah

/** Dialog barang masuk. Harga beli terisi dari harga sekarang; mengubahnya memperbarui harga beli. */
@Composable
internal fun RestockDialog(
    sparepart: SparepartEntity,
    onDismiss: () -> Unit,
    onConfirm: (quantity: Int, unitCost: Long?, supplier: String, note: String) -> Unit
) {
    var quantity by remember { mutableStateOf("") }
    var unitCost by remember(sparepart.id) {
        mutableStateOf(sparepart.buyPrice.takeIf { it > 0 }?.toString().orEmpty())
    }
    var supplier by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val count = quantity.toCount()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Stok") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = sparepart.name,
                    style = MaterialTheme.typography.titleSmall
                )
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it.digitsOnly(6) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Jumlah masuk *") },
                    singleLine = true,
                    supportingText = supporting(
                        if (count > 0) "Stok menjadi ${sparepart.stock + count}" else "Stok sekarang ${sparepart.stock}"
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = unitCost,
                    onValueChange = { unitCost = it.digitsOnly(12) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Harga beli per unit (Rp)") },
                    singleLine = true,
                    supportingText = supporting(
                        if (unitCost.isNotEmpty()) formatRupiah(unitCost.toRupiah()) else null
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = supplier,
                    onValueChange = { supplier = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Pemasok / toko (opsional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Catatan (opsional)") },
                    minLines = 2,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )
                Text(
                    text = "Harga beli yang diisi menjadi harga beli terbaru sparepart ini. Service lama tidak terpengaruh.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = count > 0,
                onClick = {
                    onConfirm(
                        count,
                        unitCost.takeIf { it.isNotEmpty() }?.toRupiah(),
                        supplier,
                        note
                    )
                }
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

/** Dialog koreksi stok: isi jumlah hasil hitung fisik, selisihnya dicatat sebagai penyesuaian. */
@Composable
internal fun CorrectionDialog(
    sparepart: SparepartEntity,
    onDismiss: () -> Unit,
    onConfirm: (actualStock: Int, note: String) -> Unit
) {
    var actual by remember(sparepart.id) { mutableStateOf(sparepart.stock.toString()) }
    var note by remember { mutableStateOf("") }

    val valid = actual.isNotEmpty()
    val delta = actual.toCount() - sparepart.stock

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Koreksi Stok") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${sparepart.name}\nTercatat di sistem: ${sparepart.stock}",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = actual,
                    onValueChange = { actual = it.digitsOnly(6) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Jumlah sebenarnya (hasil hitung) *") },
                    singleLine = true,
                    supportingText = supporting(
                        when {
                            !valid -> null
                            delta == 0 -> "Sama dengan stok tercatat."
                            else -> "Selisih ${signedCount(delta)}"
                        }
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Alasan (opsional)") },
                    placeholder = { Text("Mis. hasil stok opname, barang rusak") },
                    minLines = 2,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid && delta != 0,
                onClick = { onConfirm(actual.toCount(), note) }
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

/** Konfirmasi arsip; riwayat tetap utuh. */
@Composable
internal fun ArchiveDialog(
    sparepart: SparepartEntity,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Arsipkan sparepart?") },
        text = {
            Text(
                "\"${sparepart.name}\" tidak akan muncul lagi di daftar stok dan pencarian. " +
                    "Riwayat stok dan service yang memakainya tetap tersimpan."
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Arsipkan", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
